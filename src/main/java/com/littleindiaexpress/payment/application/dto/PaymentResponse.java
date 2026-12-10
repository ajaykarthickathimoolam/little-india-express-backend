package com.littleindiaexpress.payment.application.dto;

import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID paymentId,
        UUID orderId,
        String orderNumber,
        String method,
        String status,
        long amountDueMinor,
        Long amountCollectedMinor,
        String currency,
        String region,
        Instant createdAt,
        Instant updatedAt,
        boolean handedOver,
        String reconcileOutcome,
        String reconcileNote
) {
}
