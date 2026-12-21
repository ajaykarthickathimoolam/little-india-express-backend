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
        String city,
        Instant updatedAt
) {
}
