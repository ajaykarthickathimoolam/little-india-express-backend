package com.littleindiaexpress.ordering.application.dto;

import java.time.Instant;
import java.util.UUID;

public record OrderSummaryResponse(
        UUID orderId,
        String orderNumber,
        String status,
        Instant placedAt,
        String recipientName,
        int itemCount,
        long totalMinor,
        String currency
) {
}
