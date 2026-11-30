package br.unitins.top1.security;

import java.security.Principal;
import java.util.Arrays;

import br.unitins.top1.model.CustomerAccount;
import br.unitins.top1.repository.AccountRepository;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

@Provider
@StoreAccess
@Priority(Priorities.AUTHENTICATION)
public class StoreAccessFilter implements ContainerRequestFilter, ContainerResponseFilter {

    @Inject
    StoreTokens tokens;

    @Inject
    AccountRepository accounts;

    @Context
    ResourceInfo resource;

    @Override
    public void filter(ContainerRequestContext request) {
        String authorization = request.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            reject(request);
            return;
        }

        StoreTokens.Claims claims;
        try {
            claims = tokens.verify(authorization.substring(7));
        } catch (RuntimeException exception) {
            reject(request);
            return;
        }

        CustomerAccount account = accounts.findById(claims.accountId());
        if (account == null || account.role != claims.role()
                || account.credentialVersion != claims.credentialVersion()) {
            reject(request);
            return;
        }

        StoreAccess access = resource.getResourceMethod().getAnnotation(StoreAccess.class);
        if (access == null) {
            access = resource.getResourceClass().getAnnotation(StoreAccess.class);
        }
        if (!Arrays.asList(access.value()).contains(account.role)) {
            request.abortWith(Response.status(Response.Status.FORBIDDEN).build());
            return;
        }

        boolean secure = request.getSecurityContext().isSecure();
        request.setSecurityContext(new SecurityContext() {
            @Override
            public Principal getUserPrincipal() {
                return () -> claims.accountId().toString();
            }

            @Override
            public boolean isUserInRole(String role) {
                return claims.role().name().equals(role);
            }

            @Override
            public boolean isSecure() {
                return secure;
            }

            @Override
            public String getAuthenticationScheme() {
                return "Bearer";
            }
        });
    }

    private void reject(ContainerRequestContext request) {
        request.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer").build());
    }

    @Override
    public void filter(ContainerRequestContext request, ContainerResponseContext response) {
        response.getHeaders().putSingle(HttpHeaders.CACHE_CONTROL, "no-store");
    }
}
