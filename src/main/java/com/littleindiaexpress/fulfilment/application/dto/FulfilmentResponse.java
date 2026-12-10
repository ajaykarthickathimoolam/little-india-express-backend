package com.littleindiaexpress.fulfilment.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FulfilmentResponse(
        UUID fulfilmentId,
        UUID orderId,
        String orderNumber,
        String status,
        Instant startedAt,
        Instant updatedAt,
        Instant readyAt,
        List<Line> lines
) {

    public record Line(
            UUID variantId,
            String sku,
            String productName,
            String variantLabel,
            int quantity,
            boolean picked
    ) {
    }
}
