package com.littleindiaexpress.payment.domain.model;

import com.littleindiaexpress.shared.kernel.domain.Money;

import java.time.Instant;
import java.util.UUID;

public record CodReconciliation(
        UUID id,
        Money expected,
        Money actual,
        String outcome,
        String note,
        UUID reconciledBy,
        Instant reconciledAt
) {
}
