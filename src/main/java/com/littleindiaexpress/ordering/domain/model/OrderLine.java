package com.littleindiaexpress.ordering.domain.model;

import com.littleindiaexpress.shared.kernel.domain.Money;

import java.util.UUID;

/** Name, pack size and unit price as they were when the order was placed. */
public record OrderLine(
        UUID id,
        int lineNumber,
        UUID variantId,
        String sku,
        String productName,
        String variantLabel,
        Money unitPrice,
        int quantity,
        Money lineTotal,
        UUID reservationId
) {

    public static OrderLine of(
            int lineNumber,
            UUID variantId,
            String sku,
            String productName,
            String variantLabel,
            Money unitPrice,
            int quantity,
            UUID reservationId
    ) {
        return new OrderLine(
                UUID.randomUUID(),
                lineNumber,
                variantId,
                sku,
                productName,
                variantLabel,
                unitPrice,
                quantity,
                unitPrice.times(quantity),
                reservationId
        );
    }
}
