package com.programacion.distribuida.customers.services.interfaces;

import com.programacion.distribuida.customers.db.Customer;
import com.programacion.distribuida.customers.dtos.CustomerDto;

import java.util.List;
import java.util.Optional;

public interface CustomerService {
    List<CustomerDto> findAll();
    Optional<CustomerDto> findByIdOptional(Long id);
    Customer create(Customer customer);
}
