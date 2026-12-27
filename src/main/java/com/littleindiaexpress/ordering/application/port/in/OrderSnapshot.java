package com.littleindiaexpress.ordering.application.port.in;

import java.util.List;
import java.util.UUID;

/** Read model other modules use after checkout. Status is the order lifecycle only. */
public record OrderSnapshot(
        UUID orderId,
        String orderNumber,
        UUID customerId,
        UUID userId,
        String status,
        long totalMinor,
        String currency,
        Delivery delivery,
        List<Line> lines
) {

    public boolean isConfirmed() {
        return "CONFIRMED".equals(status);
    }

    public boolean isCancelled() {
        return "CANCELLED".equals(status);
    }

    public record Delivery(
            String recipientName,
            String phone,
            String line1,
            String line2,
            String city,
            String region,
            String postalCode
    ) {
    }

    public record Line(
            UUID variantId,
            String sku,
            String productName,
            String variantLabel,
            int quantity,
            long lineTotalMinor,
            UUID reservationId
    ) {
    }
}
