package com.littleindiaexpress.customer.application.port.out;

import com.littleindiaexpress.customer.domain.model.Address;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AddressRepository {

    Optional<Address> findById(UUID id);

    List<Address> findByCustomerId(UUID customerId);

    void save(Address address);

    void delete(UUID id);
}
