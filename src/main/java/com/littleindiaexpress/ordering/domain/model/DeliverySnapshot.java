package com.littleindiaexpress.ordering.domain.model;

/** Copied from the customer's address at checkout. Later edits to that address do not change the order. */
public record DeliverySnapshot(
        String recipientName,
        String phone,
        String line1,
        String line2,
        String city,
        String region,
        String postalCode
) {
}
