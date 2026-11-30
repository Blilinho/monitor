package br.unitins.top1.service;

import static br.unitins.top1.model.CustomerAccount.Role.ADMIN;
import static br.unitins.top1.model.CustomerAccount.Role.CUSTOMER;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;

import br.unitins.top1.dto.StoreAccountDTO.*;
import br.unitins.top1.model.CustomerAccount;
import br.unitins.top1.model.CustomerAddress;
import br.unitins.top1.repository.AccountRepository;
import br.unitins.top1.security.Passwords;
import br.unitins.top1.security.StoreTokens;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ServiceUnavailableException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class StoreAccountService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder TOKEN_ENCODER = Base64.getUrlEncoder().withoutPadding();

    @Inject
    AccountRepository accounts;

    @Inject
    EntityManager db;

    @Inject
    Passwords passwords;

    @Inject
    StoreTokens tokens;

    @Inject
    PasswordRecovery mailer;

    @Inject
    Event<RecoveryDelivery> deliveries;

    private String dummyHash;

    @PostConstruct
    void initialize() {
        dummyHash = passwords.hash(UUID.randomUUID().toString());
    }

    @Transactional
    public Profile register(SimpleRegistration registration) {
        return Profile.from(create(registration, CUSTOMER));
    }

    @Transactional
    public Profile register(CompleteRegistration registration) {
        CustomerAccount account = create(registration.account(), CUSTOMER);
        account.phone = registration.phone().strip();
        createAddress(account, registration.address());
        return Profile.from(account);
    }

    @Transactional
    public void seedAdmin(String email, String password) {
        CustomerAccount existing = accounts.byEmail(normalizeEmail(email));
        if (existing == null) {
            create(new SimpleRegistration("Administrator", email, password), ADMIN);
        } else if (existing.role != ADMIN) {
            throw new IllegalStateException("The configured administrator email belongs to a customer");
        }
    }

    private CustomerAccount create(SimpleRegistration registration, CustomerAccount.Role role) {
        CustomerAccount account = new CustomerAccount();
        account.name = registration.name().strip();
        account.email = normalizeEmail(registration.email());
        account.passwordHash = passwords.hash(registration.password());
        account.role = role;
        try {
            accounts.persistAndFlush(account);
        } catch (ConstraintViolationException exception) {
            if ("23505".equals(exception.getSQLState())) {
                throw new WebApplicationException("Email already registered", Response.Status.CONFLICT);
            }
            throw exception;
        }
        return account;
    }

    public Token login(Login login) {
        CustomerAccount account = accounts.byEmail(normalizeEmail(login.email()));
        boolean valid = passwords.matches(login.password(), account == null ? dummyHash : account.passwordHash);
        if (!valid || account == null) {
            throw new NotAuthorizedException("Invalid credentials", "Bearer");
        }
        return new Token(tokens.issue(account), "Bearer", StoreTokens.EXPIRES_IN_SECONDS, Profile.from(account));
    }

    public Profile profile(Long accountId) {
        return Profile.from(accounts.findByIdOptional(accountId).orElseThrow(NotFoundException::new));
    }

    @Transactional
    public Profile update(Long accountId, ProfileInput input) {
        CustomerAccount account = lockAccount(accountId);
        account.name = input.name().strip();
        account.phone = input.phone() == null || input.phone().isBlank() ? null : input.phone().strip();
        return Profile.from(account);
    }

    @Transactional
    public List<Address> addresses(Long accountId) {
        return db.createQuery("from CustomerAddress where account.id = :id order by id", CustomerAddress.class)
                .setParameter("id", accountId)
                .getResultList().stream().map(Address::from).toList();
    }

    @Transactional
    public Address addAddress(Long accountId, AddressInput input) {
        return Address.from(createAddress(accounts.findByIdOptional(accountId).orElseThrow(NotFoundException::new), input));
    }

    private CustomerAddress createAddress(CustomerAccount account, AddressInput input) {
        CustomerAddress address = new CustomerAddress();
        address.account = account;
        String postalCode = input.postalCode().replace("-", "");
        address.postalCode = postalCode.substring(0, 5) + "-" + postalCode.substring(5);
        address.street = input.street().strip();
        address.number = input.number().strip();
        address.complement = input.complement() == null ? null : input.complement().strip();
        address.neighborhood = input.neighborhood().strip();
        address.city = input.city().strip();
        address.state = input.state().toUpperCase(Locale.ROOT);
        db.persist(address);
        return address;
    }

    @Transactional
    public void changePassword(Long accountId, PasswordChange change) {
        CustomerAccount account = lockAccount(accountId);
        if (!passwords.matches(change.currentPassword(), account.passwordHash)) {
            throw new BadRequestException("Current password is incorrect");
        }
        replacePassword(account, change.newPassword());
    }

    @Transactional
    public void requestReset(ResetRequest request) {
        if (!mailer.isAvailable()) {
            throw new ServiceUnavailableException("Password recovery is not configured");
        }

        CustomerAccount account = accounts.lockByEmail(normalizeEmail(request.email()));
        Instant now = Instant.now();
        if (account == null || (account.resetRequestedAt != null
                && account.resetRequestedAt.isAfter(now.minusSeconds(60)))) {
            return;
        }

        byte[] randomBytes = new byte[32];
        RANDOM.nextBytes(randomBytes);
        String token = TOKEN_ENCODER.encodeToString(randomBytes);
        account.resetTokenHash = tokenHash(token);
        account.resetTokenExpiresAt = now.plusSeconds(1200);
        account.resetRequestedAt = now;
        deliveries.fire(new RecoveryDelivery(account.email, token));
    }

    @Transactional
    public void confirmReset(ResetConfirmation confirmation) {
        CustomerAccount account = accounts.lockByResetToken(tokenHash(confirmation.token()));
        if (account == null || !account.resetTokenExpiresAt.isAfter(Instant.now())) {
            throw new BadRequestException("Invalid or expired reset token");
        }
        replacePassword(account, confirmation.newPassword());
    }

    private void replacePassword(CustomerAccount account, String newPassword) {
        account.passwordHash = passwords.hash(newPassword);
        account.credentialVersion++;
        account.resetTokenHash = null;
        account.resetTokenExpiresAt = null;
    }

    private CustomerAccount lockAccount(Long accountId) {
        return accounts.findByIdOptional(accountId, LockModeType.PESSIMISTIC_WRITE).orElseThrow(NotFoundException::new);
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static String tokenHash(String token) {
        try {
            return TOKEN_ENCODER.encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
