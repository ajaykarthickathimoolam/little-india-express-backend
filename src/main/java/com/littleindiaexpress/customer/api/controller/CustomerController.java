package com.littleindiaexpress.customer.api.controller;

import com.littleindiaexpress.customer.api.request.AddAddressRequest;
import com.littleindiaexpress.customer.api.request.UpdateProfileRequest;
import com.littleindiaexpress.customer.application.command.AddAddressCommand;
import com.littleindiaexpress.customer.application.command.UpdateProfileCommand;
import com.littleindiaexpress.customer.application.dto.AddressResponse;
import com.littleindiaexpress.customer.application.dto.CustomerProfileResponse;
import com.littleindiaexpress.customer.application.port.in.ManageCustomerUseCase;
import com.littleindiaexpress.shared.infrastructure.web.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers/me")
public class CustomerController {

    private final ManageCustomerUseCase customers;

    public CustomerController(ManageCustomerUseCase customers) {
        this.customers = customers;
    }

    @GetMapping
    public CustomerProfileResponse profile() {
        return customers.profile(CurrentUser.id());
    }

    @PatchMapping
    public CustomerProfileResponse update(@Valid @RequestBody UpdateProfileRequest request) {
        return customers.updateProfile(CurrentUser.id(), new UpdateProfileCommand(request.fullName(), request.phone()));
    }

    @GetMapping("/addresses")
    public List<AddressResponse> addresses() {
        return customers.addresses(CurrentUser.id());
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(@Valid @RequestBody AddAddressRequest request) {
        return customers.addAddress(CurrentUser.id(), new AddAddressCommand(
                request.line1(),
                request.line2(),
                request.city(),
                request.region(),
                request.postalCode()
        ));
    }

    @DeleteMapping("/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@PathVariable UUID addressId) {
        customers.deleteAddress(CurrentUser.id(), addressId);
    }
}
