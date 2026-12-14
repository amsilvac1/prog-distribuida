package com.programacion.distribuida.customers.repo;

import com.programacion.distribuida.customers.db.PurchaseOrder;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
@Transactional
public class PurchaseOrderRepository implements PanacheRepositoryBase<PurchaseOrder, Long> {

    public List<PurchaseOrder> findByCustomer(Long customerId) {
        return list("customer.id", customerId);
    }
}
