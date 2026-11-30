package br.unitins.top1.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.unitins.top1.dto.CheckoutDTO;
import br.unitins.top1.dto.CheckoutDTO.Order;
import br.unitins.top1.model.CustomerAccount;
import br.unitins.top1.model.CustomerAddress;
import br.unitins.top1.model.Monitor;
import br.unitins.top1.model.StoreOrder;
import br.unitins.top1.repository.AccountRepository;
import br.unitins.top1.repository.MonitorRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
public class CheckoutService {

    @Inject
    AccountRepository accounts;

    @Inject
    MonitorRepository monitors;

    @Inject
    EntityManager db;

    @Transactional
    public Purchase place(Long accountId, UUID key, CheckoutDTO checkout) {
        CustomerAccount account = accounts.findByIdOptional(accountId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(NotFoundException::new);
        Map<Long, Integer> quantities = quantities(checkout);

        StoreOrder priorOrder = db.createQuery("""
                from StoreOrder where account.id = :accountId and requestKey = :key
                """, StoreOrder.class)
                .setParameter("accountId", accountId).setParameter("key", key)
                .getSingleResultOrNull();
        if (priorOrder != null) {
            Map<Long, Integer> priorQuantities = new LinkedHashMap<>();
            priorOrder.lines.forEach(line -> priorQuantities.put(line.monitorId(), line.quantity()));
            if (!priorOrder.addressId.equals(checkout.addressId()) || !priorQuantities.equals(quantities)) {
                throw new WebApplicationException("Idempotency-Key already used for a different order", Response.Status.CONFLICT);
            }
            return new Purchase(false, Order.from(priorOrder));
        }

        CustomerAddress address = db.createQuery("""
                from CustomerAddress where id = :addressId and account.id = :accountId
                """, CustomerAddress.class)
                .setParameter("addressId", checkout.addressId()).setParameter("accountId", accountId)
                .getSingleResultOrNull();
        if (address == null) {
            throw new NotFoundException("Address not found");
        }

        StoreOrder order = new StoreOrder();
        order.account = account;
        order.requestKey = key;
        order.addressId = address.getId();
        order.shippingAddress = address.shippingLabel();
        order.total = BigDecimal.ZERO.setScale(2);
        for (Map.Entry<Long, Integer> item : quantities.entrySet()) {
            Monitor monitor = monitors.findByIdOptional(item.getKey())
                    .orElseThrow(() -> new NotFoundException("Monitor not found: " + item.getKey()));
            Double price = monitor.getPrice();
            if (price == null || !Double.isFinite(price) || price <= 0 || price > 999_999_999) {
                throw new WebApplicationException("Monitor has no valid sale price: " + item.getKey(), Response.Status.CONFLICT);
            }
            BigDecimal unitPrice = BigDecimal.valueOf(price).setScale(2, RoundingMode.HALF_UP);
            if (unitPrice.signum() == 0) {
                throw new WebApplicationException("Monitor has no valid sale price: " + item.getKey(), Response.Status.CONFLICT);
            }
            order.lines.add(new StoreOrder.Line(monitor.getId(), monitor.getName(), item.getValue(), unitPrice));
            order.total = order.total.add(unitPrice.multiply(BigDecimal.valueOf(item.getValue())));
        }
        db.persist(order);
        return new Purchase(true, Order.from(order));
    }

    @Transactional
    public List<Order> history(Long accountId) {
        return db.createQuery("from StoreOrder where account.id = :accountId order by id desc", StoreOrder.class)
                .setParameter("accountId", accountId)
                .getResultList().stream().map(Order::from).toList();
    }

    private Map<Long, Integer> quantities(CheckoutDTO checkout) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (CheckoutDTO.Item item : checkout.items()) {
            if (quantities.merge(item.monitorId(), item.quantity(), Integer::sum) > 100) {
                throw new BadRequestException("Maximum quantity per monitor is 100");
            }
        }
        return quantities;
    }

    public record Purchase(boolean created, Order order) {
    }
}
