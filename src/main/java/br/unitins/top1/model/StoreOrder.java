package br.unitins.top1.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "request_key"}))
public class StoreOrder extends DefaultEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    public CustomerAccount account;

    @Column(name = "request_key", nullable = false)
    public UUID requestKey;

    @Column(nullable = false)
    public Long addressId;

    @Column(nullable = false, length = 430)
    public String shippingAddress;

    @Column(nullable = false, precision = 19, scale = 2)
    public BigDecimal total;

    @ElementCollection
    @CollectionTable(name = "store_order_line", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "line_number")
    public List<Line> lines = new ArrayList<>();

    @Embeddable
    public record Line(
            @Column(nullable = false) Long monitorId,
            @Column(nullable = false) String name,
            @Column(nullable = false) int quantity,
            @Column(nullable = false, precision = 19, scale = 2) BigDecimal unitPrice
    ) {
    }
}
