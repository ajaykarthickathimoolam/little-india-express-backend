package com.littleindiaexpress.ordering.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID orderId,
        String orderNumber,
        String status,
        Instant placedAt,
        Instant updatedAt,
        long subtotalMinor,
        long totalMinor,
        String currency,
        Delivery delivery,
        List<Line> lines,
        List<StatusChange> history
) {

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
            long unitPriceMinor,
            int quantity,
            long lineTotalMinor
    ) {
    }

    public record StatusChange(String fromStatus, String toStatus, String reason, Instant changedAt) {
    }
}
