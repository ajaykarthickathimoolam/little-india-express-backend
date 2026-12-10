package com.littleindiaexpress.reporting.application.dto;

import java.time.Instant;
import java.util.UUID;

public record CodReportRow(
        UUID paymentId,
        UUID orderId,
        String orderNumber,
        String status,
        long amountDueMinor,
        Long amountCollectedMinor,
        String reconcileOutcome,
        Instant updatedAt
) {
}
