package com.littleindiaexpress.customer.application.service;

import com.littleindiaexpress.customer.application.command.AddAddressCommand;
import com.littleindiaexpress.customer.application.command.UpdateProfileCommand;
import com.littleindiaexpress.customer.application.dto.AddressResponse;
import com.littleindiaexpress.customer.application.dto.CustomerProfileResponse;
import com.littleindiaexpress.customer.application.dto.CustomerSummaryResponse;
import com.littleindiaexpress.customer.application.port.in.CreateCustomerProfileCommand;
import com.littleindiaexpress.customer.application.port.in.CreateCustomerProfileUseCase;
import com.littleindiaexpress.customer.application.port.in.CustomerContact;
import com.littleindiaexpress.customer.application.port.in.DeliveryAddress;
import com.littleindiaexpress.customer.application.port.in.FindCustomerContactUseCase;
import com.littleindiaexpress.customer.application.port.in.FindDeliveryAddressUseCase;
import com.littleindiaexpress.customer.application.port.in.ManageCustomerUseCase;
import com.littleindiaexpress.customer.application.port.out.AddressRepository;
import com.littleindiaexpress.customer.application.port.out.CustomerRepository;
import com.littleindiaexpress.customer.domain.exception.InvalidCustomerStateException;
import com.littleindiaexpress.customer.domain.model.Address;
import com.littleindiaexpress.customer.domain.model.Customer;
import com.littleindiaexpress.customer.domain.policy.AddressOwnershipPolicy;
import com.littleindiaexpress.shared.application.messaging.PhoneNumbers;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CustomerApplicationService
        implements CreateCustomerProfileUseCase, ManageCustomerUseCase, FindDeliveryAddressUseCase,
        FindCustomerContactUseCase {

    private final CustomerRepository customers;
    private final AddressRepository addresses;
    private final AddressOwnershipPolicy ownership = new AddressOwnershipPolicy();
    private final Clock clock;
    private final String defaultCountryCode;

    public CustomerApplicationService(
            CustomerRepository customers,
            AddressRepository addresses,
            Clock clock,
            @Value("${lie.sms.default-country-code:}") String defaultCountryCode
    ) {
        this.customers = customers;
        this.addresses = addresses;
        this.clock = clock;
        this.defaultCountryCode = defaultCountryCode;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CustomerContact> findByCustomerId(UUID customerId) {
        return customers.findCustomerById(customerId)
                .map(customer -> new CustomerContact(
                        customer.id(),
                        customer.fullName(),
                        customer.email(),
                        customer.phone()
                ));
    }

    @Override
    @Transactional
    public void create(CreateCustomerProfileCommand command) {
        if (customers.findByUserId(command.userId()).isPresent()) {
            throw new IllegalStateException("Customer profile already exists for user " + command.userId());
        }
        customers.save(Customer.register(
                UUID.randomUUID(),
                command.userId(),
                command.fullName(),
                command.email(),
                validPhone(command.phone()),
                clock.instant()
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerProfileResponse profile(UUID userId) {
        return toProfile(requireCustomer(userId));
    }

    @Override
    @Transactional
    public CustomerProfileResponse updateProfile(UUID userId, UpdateProfileCommand command) {
        Customer updated = requireCustomer(userId)
                .withContact(command.fullName(), validPhone(command.phone()), clock.instant());
        customers.save(updated);
        return toProfile(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> addresses(UUID userId) {
        Customer customer = requireCustomer(userId);
        return addresses.findByCustomerId(customer.id()).stream().map(this::toAddress).toList();
    }

    @Override
    @Transactional
    public AddressResponse addAddress(UUID userId, AddAddressCommand command) {
        Customer customer = requireCustomer(userId);
        Address address = Address.create(
                UUID.randomUUID(),
                customer.id(),
                command.line1(),
                command.line2(),
                command.city(),
                command.region(),
                command.postalCode(),
                clock.instant()
        );
        addresses.save(address);
        return toAddress(address);
    }

    @Override
    @Transactional
    public void deleteAddress(UUID userId, UUID addressId) {
        Customer customer = requireCustomer(userId);
        Address address = addresses.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Address " + addressId + " was not found"));
        ownership.assertOwned(customer.id(), address);
        addresses.delete(addressId);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryAddress deliveryAddress(UUID userId, UUID addressId) {
        Customer customer = requireCustomer(userId);
        Address address = addresses.findById(addressId)
                .orElseThrow(() -> new ResourceNotFoundException("Address " + addressId + " was not found"));
        ownership.assertOwned(customer.id(), address);
        return new DeliveryAddress(
                customer.id(),
                address.id(),
                customer.fullName(),
                customer.phone(),
                address.line1(),
                address.line2(),
                address.city(),
                address.region(),
                address.postalCode()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerSummaryResponse> listCustomers() {
        return customers.findAll().stream()
                .map(customer -> new CustomerSummaryResponse(
                        customer.id(),
                        customer.fullName(),
                        customer.email(),
                        customer.phone()
                ))
                .toList();
    }

    private String validPhone(String phone) {
        String normalized = PhoneNumbers.normalize(phone, defaultCountryCode);
        if (normalized == null) {
            throw new InvalidCustomerStateException(
                    "Enter a valid phone number. Start with + and the country code if it is not a local number.");
        }
        return normalized;
    }

    private Customer requireCustomer(UUID userId) {
        return customers.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No customer profile for this account"));
    }

    private CustomerProfileResponse toProfile(Customer customer) {
        return new CustomerProfileResponse(
                customer.id(),
                customer.userId(),
                customer.fullName(),
                customer.email(),
                customer.phone()
        );
    }

    private AddressResponse toAddress(Address address) {
        return new AddressResponse(
                address.id(),
                address.line1(),
                address.line2(),
                address.city(),
                address.region(),
                address.postalCode()
        );
    }
}
