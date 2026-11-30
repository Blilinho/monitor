package br.unitins.top1.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import br.unitins.top1.model.CustomerAccount;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.Startup;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.auth.JWTOptions;
import io.vertx.ext.auth.impl.jose.JWK;
import io.vertx.ext.auth.impl.jose.JWT;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
@Startup
public class StoreTokens {

    public static final int EXPIRES_IN_SECONDS = 3600;
    private static final String ALGORITHM = "HS256";
    private static final String ISSUER = "monitor-store";
    private static final String AUDIENCE = "monitor-store-api";

    @ConfigProperty(name = "monitor.jwt.secret")
    Optional<String> configuredSecret;

    private JWT jwt;

    @PostConstruct
    void initialize() {
        byte[] secret;
        if (configuredSecret.isPresent()) {
            secret = Base64.getDecoder().decode(configuredSecret.get());
        } else {
            if (LaunchMode.current() == LaunchMode.NORMAL) {
                throw new IllegalStateException("Set MONITOR_JWT_SECRET to a Base64-encoded random key");
            }
            secret = new byte[32];
            new SecureRandom().nextBytes(secret);
        }
        if (secret.length < 32) {
            throw new IllegalStateException("MONITOR_JWT_SECRET must contain at least 32 random bytes");
        }

        jwt = new JWT().addJWK(new JWK(new JsonObject()
                .put("kty", "oct")
                .put("alg", ALGORITHM)
                .put("k", Base64.getUrlEncoder().withoutPadding().encodeToString(secret))));
    }

    public String issue(CustomerAccount account) {
        return jwt.sign(new JsonObject()
                .put("role", account.role.name())
                .put("ver", account.credentialVersion),
                new JWTOptions().setAlgorithm(ALGORITHM)
                        .setSubject(account.getId().toString())
                        .setIssuer(ISSUER)
                        .addAudience(AUDIENCE)
                        .setExpiresInSeconds(EXPIRES_IN_SECONDS));
    }

    public Claims verify(String token) {
        int headerEnd = token.indexOf('.');
        if (headerEnd < 1 || token.length() > 4096) {
            throw new IllegalArgumentException("Invalid bearer token");
        }
        String header = new String(Base64.getUrlDecoder().decode(token.substring(0, headerEnd)),
                StandardCharsets.UTF_8);
        if (!ALGORITHM.equals(new JsonObject(header).getString("alg"))) {
            throw new IllegalArgumentException("Invalid bearer token algorithm");
        }

        JsonObject payload = jwt.decode(token);
        long now = Instant.now().getEpochSecond();
        if (!ISSUER.equals(payload.getString("iss")) || !AUDIENCE.equals(payload.getValue("aud"))
                || payload.getLong("exp", 0L) <= now || payload.getLong("iat", Long.MAX_VALUE) > now
                || payload.getLong("nbf", 0L) > now) {
            throw new IllegalArgumentException("Invalid bearer token claims");
        }

        return new Claims(Long.parseLong(payload.getString("sub")),
                CustomerAccount.Role.valueOf(payload.getString("role")), payload.getLong("ver"));
    }

    public record Claims(Long accountId, CustomerAccount.Role role, long credentialVersion) {
    }
}
