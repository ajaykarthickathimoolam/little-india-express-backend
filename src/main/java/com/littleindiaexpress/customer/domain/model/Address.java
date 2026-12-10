package com.littleindiaexpress.customer.domain.model;

import com.littleindiaexpress.customer.domain.exception.InvalidCustomerStateException;

import java.time.Instant;
import java.util.UUID;

public record Address(
        UUID id,
        UUID customerId,
        String line1,
        String line2,
        String city,
        String region,
        String postalCode,
        Instant createdAt
) {

    public Address {
        require(line1, "Address line is required");
        require(city, "City is required");
        require(region, "Region is required");
        require(postalCode, "Postal code is required");
    }

    public static Address create(
            UUID id,
            UUID customerId,
            String line1,
            String line2,
            String city,
            String region,
            String postalCode,
            Instant createdAt
    ) {
        return new Address(
                id,
                customerId,
                line1.trim(),
                line2 == null || line2.isBlank() ? null : line2.trim(),
                city.trim(),
                region.trim(),
                postalCode.trim(),
                createdAt
        );
    }

    private static void require(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new InvalidCustomerStateException(message);
        }
    }
}
