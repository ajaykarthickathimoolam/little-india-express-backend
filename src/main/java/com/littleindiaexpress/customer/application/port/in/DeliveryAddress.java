package com.littleindiaexpress.customer.application.port.in;

import java.util.UUID;

public record DeliveryAddress(
        UUID customerId,
        UUID addressId,
        String recipientName,
        String phone,
        String line1,
        String line2,
        String city,
        String region,
        String postalCode
) {
}
