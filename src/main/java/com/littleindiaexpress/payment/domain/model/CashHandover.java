package com.littleindiaexpress.payment.domain.model;

import com.littleindiaexpress.shared.kernel.domain.Money;

import java.time.Instant;
import java.util.UUID;

public record CashHandover(
        UUID id,
        Money amount,
        UUID handedOverBy,
        String receivedBy,
        Instant handedOverAt
) {
}
