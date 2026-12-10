package com.littleindiaexpress.customer.infrastructure.persistence.adapter;

import com.littleindiaexpress.customer.application.port.out.AddressRepository;
import com.littleindiaexpress.customer.application.port.out.CustomerRepository;
import com.littleindiaexpress.customer.domain.model.Address;
import com.littleindiaexpress.customer.domain.model.Customer;
import com.littleindiaexpress.customer.infrastructure.persistence.entity.AddressEntity;
import com.littleindiaexpress.customer.infrastructure.persistence.entity.CustomerEntity;
import com.littleindiaexpress.customer.infrastructure.persistence.repository.AddressJpaRepository;
import com.littleindiaexpress.customer.infrastructure.persistence.repository.CustomerJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CustomerPersistenceAdapter implements CustomerRepository, AddressRepository {

    private final CustomerJpaRepository customers;
    private final AddressJpaRepository addresses;

    public CustomerPersistenceAdapter(CustomerJpaRepository customers, AddressJpaRepository addresses) {
        this.customers = customers;
        this.addresses = addresses;
    }

    @Override
    public Optional<Customer> findCustomerById(UUID customerId) {
        return customers.findById(customerId).map(this::toDomain);
    }

    @Override
    public Optional<Customer> findByUserId(UUID userId) {
        return customers.findByUserId(userId).map(this::toDomain);
    }

    @Override
    public List<Customer> findAll() {
        return customers.findAllByOrderByFullNameAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public void save(Customer customer) {
        customers.save(new CustomerEntity(
                customer.id(),
                customer.userId(),
                customer.fullName(),
                customer.email(),
                customer.phone(),
                customer.createdAt(),
                customer.updatedAt()
        ));
    }

    @Override
    public Optional<Address> findById(UUID id) {
        return addresses.findById(id).map(this::toDomain);
    }

    @Override
    public List<Address> findByCustomerId(UUID customerId) {
        return addresses.findByCustomerIdOrderByCreatedAtAsc(customerId).stream().map(this::toDomain).toList();
    }

    @Override
    public void save(Address address) {
        addresses.save(new AddressEntity(
                address.id(),
                address.customerId(),
                address.line1(),
                address.line2(),
                address.city(),
                address.region(),
                address.postalCode(),
                address.createdAt()
        ));
    }

    @Override
    public void delete(UUID id) {
        addresses.deleteById(id);
    }

    private Customer toDomain(CustomerEntity entity) {
        return new Customer(
                entity.getId(),
                entity.getUserId(),
                entity.getFullName(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private Address toDomain(AddressEntity entity) {
        return new Address(
                entity.getId(),
                entity.getCustomerId(),
                entity.getLine1(),
                entity.getLine2(),
                entity.getCity(),
                entity.getRegion(),
                entity.getPostalCode(),
                entity.getCreatedAt()
        );
    }
}
