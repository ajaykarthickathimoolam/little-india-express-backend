package com.littleindiaexpress.customer.application.port.out;

import com.littleindiaexpress.customer.domain.model.Customer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {

    Optional<Customer> findCustomerById(UUID customerId);

    Optional<Customer> findByUserId(UUID userId);

    List<Customer> findAll();

    void save(Customer customer);
}
