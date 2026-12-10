package com.littleindiaexpress.customer.application.port.in;

import java.util.UUID;

public interface FindDeliveryAddressUseCase {

    /** Fails with ADDRESS_NOT_OWNED when the address belongs to another customer. */
    DeliveryAddress deliveryAddress(UUID userId, UUID addressId);
}
