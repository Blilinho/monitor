package br.unitins.top1.security;

import static br.unitins.top1.model.CustomerAccount.Role.ADMIN;
import static br.unitins.top1.model.CustomerAccount.Role.CUSTOMER;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.annotation.ElementType;

import br.unitins.top1.model.CustomerAccount.Role;
import jakarta.ws.rs.NameBinding;

@NameBinding
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface StoreAccess {
    Role[] value() default {ADMIN, CUSTOMER};
}
