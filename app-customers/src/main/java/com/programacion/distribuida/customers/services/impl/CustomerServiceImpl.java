package com.programacion.distribuida.customers.services.impl;

import com.programacion.distribuida.customers.db.Customer;
import com.programacion.distribuida.customers.dtos.CustomerDto;
import com.programacion.distribuida.customers.repo.CustomerRepository;
import com.programacion.distribuida.customers.services.interfaces.CustomerService;
import com.programacion.distribuida.customers.services.interfaces.PurchaseOrderService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
@Transactional
public class CustomerServiceImpl implements CustomerService {

    final CustomerRepository customerRepository;
    final PurchaseOrderService purchaseOrderService;

    @Inject
    public CustomerServiceImpl(
            CustomerRepository customerRepository,
            PurchaseOrderService purchaseOrderService) {
        this.customerRepository = customerRepository;
        this.purchaseOrderService = purchaseOrderService;
    }

    public CustomerDto toDto(Customer customer) {
        return CustomerDto.builder()
                .id(customer.getId())
                .name(customer.getName())
                .email(customer.getEmail())
                .version(customer.getVersion())
                .purchaseOrders(purchaseOrderService.findByCustomer(customer.getId()))
                .build();
    }

    @Override
    public List<CustomerDto> findAll() {
        return customerRepository.streamAll()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<CustomerDto> findByIdOptional(Long id) {
        return customerRepository.findByIdOptional(id)
                .map(this::toDto);
    }

    @Override
    public Customer create(Customer customer) {
        customer.setId(null);
        customerRepository.persist(customer);
        return customer;
    }
}
