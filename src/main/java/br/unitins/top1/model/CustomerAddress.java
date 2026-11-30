package br.unitins.top1.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;

@Entity
public class CustomerAddress extends DefaultEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    public CustomerAccount account;

    @Column(nullable = false, length = 9)
    public String postalCode;

    @Column(nullable = false, length = 120)
    public String street;

    @Column(nullable = false, length = 16)
    public String number;

    @Column(length = 80)
    public String complement;

    @Column(nullable = false, length = 80)
    public String neighborhood;

    @Column(nullable = false, length = 80)
    public String city;

    @Column(nullable = false, length = 2)
    public String state;

    public String shippingLabel() {
        String line = street + ", " + number;
        if (complement != null && !complement.isBlank()) {
            line += ", " + complement;
        }
        return line + " - " + neighborhood + ", " + city + " - " + state + ", " + postalCode;
    }
}
