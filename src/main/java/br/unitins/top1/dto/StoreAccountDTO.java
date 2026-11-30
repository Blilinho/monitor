package br.unitins.top1.dto;

import br.unitins.top1.model.CustomerAccount;
import br.unitins.top1.model.CustomerAddress;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class StoreAccountDTO {

    private StoreAccountDTO() {
    }

    public record Login(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password
    ) {
    }

    public record SimpleRegistration(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 128) String password
    ) {
    }

    public record CompleteRegistration(
            @NotNull @Valid SimpleRegistration account,
            @NotBlank @Size(max = 20) String phone,
            @NotNull @Valid AddressInput address
    ) {
    }

    public record ProfileInput(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 20) String phone
    ) {
    }

    public record PasswordChange(
            @NotBlank @Size(max = 128) String currentPassword,
            @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {
    }

    public record ResetRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record ResetConfirmation(
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
            @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {
    }

    public record AddressInput(
            @NotBlank @Pattern(regexp = "[0-9]{5}-?[0-9]{3}") String postalCode,
            @NotBlank @Size(max = 120) String street,
            @NotBlank @Size(max = 16) String number,
            @Size(max = 80) String complement,
            @NotBlank @Size(max = 80) String neighborhood,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Pattern(regexp = "(?i)AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO") String state
    ) {
    }

    public record Profile(Long id, String name, String email, String phone, CustomerAccount.Role role) {
        public static Profile from(CustomerAccount account) {
            return new Profile(account.getId(), account.name, account.email, account.phone, account.role);
        }
    }

    public record Address(Long id, String postalCode, String street, String number, String complement,
                          String neighborhood, String city, String state) {
        public static Address from(CustomerAddress address) {
            return new Address(address.getId(), address.postalCode, address.street, address.number, address.complement,
                    address.neighborhood, address.city, address.state);
        }
    }

    public record Token(String accessToken, String tokenType, int expiresIn, Profile account) {
    }
}
