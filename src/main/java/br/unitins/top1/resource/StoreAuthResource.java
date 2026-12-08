package br.unitins.top1.resource;

import org.eclipse.microprofile.openapi.annotations.enums.SecuritySchemeType;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.security.SecurityScheme;
import org.jboss.logging.Logger;

import br.unitins.top1.dto.StoreAccountDTO.*;
import br.unitins.top1.security.StoreAccess;
import br.unitins.top1.service.StoreAccountService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@SecurityScheme(securitySchemeName = "storeBearer", type = SecuritySchemeType.HTTP,
        scheme = "bearer", bearerFormat = "JWT")
public class StoreAuthResource {

    private static final Logger LOG = Logger.getLogger(StoreAuthResource.class);

    @Inject
    StoreAccountService accounts;

    @Context
    SecurityContext security;

    @POST
    @Path("/login")
    public Response login(@NotNull @Valid Login input) {
        LOG.debug("Tentativa de login recebida");
        Token token;
        try {
            token = accounts.login(input);
        } catch (NotAuthorizedException exception) {
            LOG.warn("Login recusado por credenciais inválidas");
            throw exception;
        }
        LOG.info("Login realizado");
        return Response.ok(token).header(HttpHeaders.CACHE_CONTROL, "no-store").build();
    }

    @POST
    @Path("/register")
    public Response register(@NotNull @Valid SimpleRegistration input) {
        Profile profile = accounts.register(input);
        LOG.info("Cadastro simples concluído");
        return Response.status(Response.Status.CREATED).entity(profile).build();
    }

    @POST
    @Path("/register/complete")
    public Response registerComplete(@NotNull @Valid CompleteRegistration input) {
        Profile profile = accounts.register(input);
        LOG.info("Cadastro completo concluído");
        return Response.status(Response.Status.CREATED).entity(profile).build();
    }

    @GET
    @Path("/me")
    @StoreAccess
    @SecurityRequirement(name = "storeBearer")
    public Profile me() {
        LOG.debug("Consulta ao perfil solicitada");
        return accounts.profile(Long.valueOf(security.getUserPrincipal().getName()));
    }

    @PUT
    @Path("/alterar-senha")
    @StoreAccess
    @SecurityRequirement(name = "storeBearer")
    public Response changePassword(@NotNull @Valid PasswordChange input) {
        accounts.changePassword(Long.valueOf(security.getUserPrincipal().getName()), input);
        LOG.info("Senha alterada");
        return Response.noContent().build();
    }

    @POST
    @Path("/password-reset/request")
    public Response requestReset(@NotNull @Valid ResetRequest input) {
        accounts.requestReset(input);
        LOG.info("Solicitação de recuperação de senha aceita");
        return Response.accepted().build();
    }

    @POST
    @Path("/password-reset/confirm")
    public Response confirmReset(@NotNull @Valid ResetConfirmation input) {
        accounts.confirmReset(input);
        LOG.info("Redefinição de senha concluída");
        return Response.noContent().build();
    }
}
