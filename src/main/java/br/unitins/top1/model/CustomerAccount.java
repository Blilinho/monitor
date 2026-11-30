package br.unitins.top1.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Entity
public class CustomerAccount extends DefaultEntity {

    public enum Role { ADMIN, CUSTOMER }

    @Column(nullable = false, length = 100)
    public String name;

    @Column(nullable = false, unique = true, length = 254)
    public String email;

    @Column(length = 20)
    public String phone;

    @Column(nullable = false)
    public String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    public Role role;

    @Column(nullable = false)
    public long credentialVersion;

    @Column(unique = true, length = 43)
    public String resetTokenHash;

    public Instant resetTokenExpiresAt;
    public Instant resetRequestedAt;
}
