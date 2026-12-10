package com.littleindiaexpress.delivery.domain.model;

public record DeliveryAddress(
        String recipientName,
        String phone,
        String line1,
        String line2,
        String city,
        String region,
        String postalCode
) {
}
