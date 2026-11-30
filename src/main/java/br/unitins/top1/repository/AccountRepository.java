package br.unitins.top1.repository;

import br.unitins.top1.model.CustomerAccount;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;

@ApplicationScoped
public class AccountRepository implements PanacheRepository<CustomerAccount> {

    public CustomerAccount byEmail(String email) {
        return find("email", email).firstResult();
    }

    public CustomerAccount lockByEmail(String email) {
        return find("email", email).withLock(LockModeType.PESSIMISTIC_WRITE).firstResult();
    }

    public CustomerAccount lockByResetToken(String tokenHash) {
        return find("resetTokenHash", tokenHash).withLock(LockModeType.PESSIMISTIC_WRITE).firstResult();
    }
}
