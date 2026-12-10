package com.littleindiaexpress.customer.application.port.in;

import com.littleindiaexpress.customer.application.command.AddAddressCommand;
import com.littleindiaexpress.customer.application.command.UpdateProfileCommand;
import com.littleindiaexpress.customer.application.dto.AddressResponse;
import com.littleindiaexpress.customer.application.dto.CustomerProfileResponse;
import com.littleindiaexpress.customer.application.dto.CustomerSummaryResponse;

import java.util.List;
import java.util.UUID;

public interface ManageCustomerUseCase {

    CustomerProfileResponse profile(UUID userId);

    CustomerProfileResponse updateProfile(UUID userId, UpdateProfileCommand command);

    List<AddressResponse> addresses(UUID userId);

    AddressResponse addAddress(UUID userId, AddAddressCommand command);

    void deleteAddress(UUID userId, UUID addressId);

    List<CustomerSummaryResponse> listCustomers();
}
