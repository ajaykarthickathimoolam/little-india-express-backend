package com.littleindiaexpress.ordering.domain.model;

import java.time.Instant;
import java.util.UUID;

public record OrderStatusChange(
        UUID id,
        UUID orderId,
        OrderStatus from,
        OrderStatus to,
        String reason,
        UUID changedBy,
        Instant changedAt
) {
}
