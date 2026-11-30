package br.unitins.top1.resource;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import br.unitins.top1.service.PasswordRecovery;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;

@Alternative
@Priority(1)
@ApplicationScoped
public class TestPasswordRecovery implements PasswordRecovery {

    private final BlockingQueue<Message> sent = new LinkedBlockingQueue<>();

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public void send(String recipient, String token) {
        sent.add(new Message(recipient, token));
    }

    Message awaitDelivery() throws InterruptedException {
        return sent.poll(5, TimeUnit.SECONDS);
    }

    record Message(String recipient, String token) {
    }
}
