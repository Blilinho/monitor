package br.unitins.top1.service;

import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

@ApplicationScoped
public class AdminSetup {

    @Inject
    StoreAccountService accounts;

    @ConfigProperty(name = "monitor.admin.email")
    Optional<String> email;

    @ConfigProperty(name = "monitor.admin.password")
    Optional<String> password;

    void onStart(@Observes StartupEvent event) {
        if (email.isEmpty() && password.isEmpty()) {
            return;
        }

        if (email.isEmpty() || password.isEmpty() || password.get().length() < 8) {
            throw new IllegalStateException("Set MONITOR_ADMIN_EMAIL and MONITOR_ADMIN_PASSWORD (minimum 8 characters)");
        }
        accounts.seedAdmin(email.get(), password.get());
    }
}
