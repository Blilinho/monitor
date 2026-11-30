package br.unitins.top1.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.ObservesAsync;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;

public record RecoveryDelivery(String recipient, String token) {

    @ApplicationScoped
    public static class Dispatcher {

        @Inject
        Event<RecoveryDelivery> deliveries;

        @Inject
        PasswordRecovery mailer;

        void afterCommit(@Observes(during = TransactionPhase.AFTER_SUCCESS) RecoveryDelivery delivery) {
            deliveries.fireAsync(delivery);
        }

        void deliver(@ObservesAsync RecoveryDelivery delivery) {
            mailer.send(delivery.recipient(), delivery.token());
        }
    }
}
