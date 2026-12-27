package com.littleindiaexpress.delivery.application.dto;

import java.time.Instant;
import java.util.UUID;

public record DeliverySummaryResponse(
        UUID deliveryId,
        UUID orderId,
        String orderNumber,
        String status,
        UUID driverUserId,
        String driverName,
        String recipientName,
        String phone,
        String line1,
        String city,
        String paymentMethod,
        Long amountDueMinor,
        String currency,
        Instant updatedAt
) {
}
