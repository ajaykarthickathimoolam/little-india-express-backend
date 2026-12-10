package com.littleindiaexpress.payment.domain.model;

import java.time.Instant;
import java.util.UUID;

public record PaymentAttempt(
        UUID id,
        String provider,
        String outcome,
        String providerRef,
        Instant attemptedAt
) {

    public static PaymentAttempt succeeded(String provider, String providerRef, Instant at) {
        return new PaymentAttempt(UUID.randomUUID(), provider, "SUCCEEDED", providerRef, at);
    }
}
