package com.littleindiaexpress.customer.application.dto;

import java.util.UUID;

public record AddressResponse(
        UUID addressId,
        String line1,
        String line2,
        String city,
        String region,
        String postalCode
) {
}
