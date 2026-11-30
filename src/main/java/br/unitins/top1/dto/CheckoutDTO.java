package br.unitins.top1.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import br.unitins.top1.model.StoreOrder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CheckoutDTO(
        @NotNull @Positive Long addressId,
        @NotNull @Size(min = 1, max = 50) List<@NotNull @Valid Item> items
) {
    public record Item(@NotNull @Positive Long monitorId, @Positive @Max(100) int quantity) {
    }

    public record Order(Long id, LocalDateTime createdAt, Long addressId, String shippingAddress,
                        List<StoreOrder.Line> items, BigDecimal total) {
        public static Order from(StoreOrder order) {
            return new Order(order.getId(), order.getCreatedAt(), order.addressId, order.shippingAddress,
                    List.copyOf(order.lines), order.total);
        }
    }
}
