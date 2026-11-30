package br.unitins.top1.service;

public interface PasswordRecovery {
    boolean isAvailable();

    void send(String recipient, String token);
}
