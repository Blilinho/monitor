package br.unitins.top1.service;

import java.util.List;

import br.unitins.top1.dto.StoreProductDTO;
import br.unitins.top1.model.CustomerAccount;
import br.unitins.top1.model.Monitor;
import br.unitins.top1.model.WishlistItem;
import br.unitins.top1.repository.AccountRepository;
import br.unitins.top1.repository.MonitorRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

@ApplicationScoped
public class StoreCatalogService {

    @Inject
    MonitorRepository monitors;

    @Inject
    AccountRepository accounts;

    @Inject
    EntityManager db;

    @Transactional
    public List<StoreProductDTO> search(String name) {
        List<Monitor> products = name == null || name.isBlank() ? monitors.listAll() : monitors.findByName(name.strip());
        return products.stream().map(StoreProductDTO::from).toList();
    }

    @Transactional
    public StoreProductDTO product(Long monitorId) {
        return StoreProductDTO.from(findMonitor(monitorId));
    }

    @Transactional
    public List<StoreProductDTO> wishlist(Long accountId) {
        return db.createQuery("""
                select item.monitor from WishlistItem item
                where item.account.id = :accountId order by item.id
                """, Monitor.class)
                .setParameter("accountId", accountId)
                .getResultList().stream().map(StoreProductDTO::from).toList();
    }

    @Transactional
    public void addWish(Long accountId, Long monitorId) {
        CustomerAccount account = accounts.findByIdOptional(accountId, LockModeType.PESSIMISTIC_WRITE)
                .orElseThrow(NotFoundException::new);
        Monitor monitor = findMonitor(monitorId);
        if (db.createQuery("""
                from WishlistItem where account.id = :accountId and monitor.id = :monitorId
                """, WishlistItem.class)
                .setParameter("accountId", accountId)
                .setParameter("monitorId", monitorId)
                .getResultList().isEmpty()) {
            WishlistItem item = new WishlistItem();
            item.account = account;
            item.monitor = monitor;
            db.persist(item);
        }
    }

    @Transactional
    public void removeWish(Long accountId, Long monitorId) {
        db.createQuery("""
                delete from WishlistItem where account.id = :accountId and monitor.id = :monitorId
                """).setParameter("accountId", accountId).setParameter("monitorId", monitorId).executeUpdate();
    }

    private Monitor findMonitor(Long monitorId) {
        return monitors.findByIdOptional(monitorId).orElseThrow(() -> new NotFoundException("Monitor not found"));
    }
}
