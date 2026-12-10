package com.littleindiaexpress.fulfilment.application.dto;

import java.time.Instant;
import java.util.UUID;

public record FulfilmentSummaryResponse(
        UUID fulfilmentId,
        UUID orderId,
        String orderNumber,
        String status,
        Instant updatedAt,
        int lineCount,
        int pickedCount
) {
}
