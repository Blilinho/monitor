package br.unitins.top1.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class BrevoPasswordRecovery implements PasswordRecovery {

    private static final Logger LOG = Logger.getLogger(BrevoPasswordRecovery.class);
    private static final URI MAIL_API = URI.create("https://api.brevo.com/v3/smtp/email");
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @ConfigProperty(name = "monitor.recovery.brevo-api-key")
    Optional<String> apiKey;

    @ConfigProperty(name = "monitor.recovery.sender")
    Optional<String> sender;

    @Override
    public boolean isAvailable() {
        return apiKey.isPresent() && sender.isPresent();
    }

    @Override
    public void send(String recipient, String token) {
        JsonObject payload = new JsonObject()
                .put("sender", new JsonObject().put("email", sender.orElseThrow()))
                .put("to", new JsonArray().add(new JsonObject().put("email", recipient)))
                .put("subject", "Recuperação de senha | Monitor")
                .put("textContent", "Seu código de recuperação, válido por 20 minutos: " + token);

        HttpRequest request = HttpRequest.newBuilder(MAIL_API)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("api-key", apiKey.orElseThrow())
                .POST(HttpRequest.BodyPublishers.ofString(payload.encode()))
                .build();
        try {
            int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status != 201) {
                LOG.warnf("O provedor de recuperação respondeu HTTP %d", status);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            LOG.warn("Envio de recuperação interrompido");
        } catch (IOException exception) {
            LOG.warn("Falha de conexão com o provedor de recuperação");
        }
    }
}
