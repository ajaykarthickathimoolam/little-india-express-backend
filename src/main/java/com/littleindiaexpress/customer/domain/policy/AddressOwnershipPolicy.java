package com.littleindiaexpress.customer.domain.policy;

import com.littleindiaexpress.customer.domain.exception.AddressNotOwnedException;
import com.littleindiaexpress.customer.domain.model.Address;

import java.util.UUID;

public final class AddressOwnershipPolicy {

    public void assertOwned(UUID customerId, Address address) {
        if (!address.customerId().equals(customerId)) {
            throw new AddressNotOwnedException();
        }
    }
}
