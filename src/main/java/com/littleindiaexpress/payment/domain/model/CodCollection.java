package com.littleindiaexpress.payment.domain.model;

import com.littleindiaexpress.shared.kernel.domain.Money;

import java.time.Instant;
import java.util.UUID;

public record CodCollection(
        UUID id,
        UUID deliveryId,
        Money amount,
        UUID collectedBy,
        Instant collectedAt
) {
}
