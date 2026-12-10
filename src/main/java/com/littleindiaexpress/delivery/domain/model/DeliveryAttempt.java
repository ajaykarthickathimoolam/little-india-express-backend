package com.littleindiaexpress.delivery.domain.model;

import java.time.Instant;
import java.util.UUID;

public record DeliveryAttempt(
        UUID id,
        DeliveryStatus outcome,
        String note,
        Instant attemptedAt
) {
}
