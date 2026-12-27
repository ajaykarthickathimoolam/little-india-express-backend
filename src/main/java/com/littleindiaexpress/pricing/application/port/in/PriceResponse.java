package com.littleindiaexpress.pricing.application.port.in;

import java.time.Instant;
import java.util.UUID;

public record PriceResponse(
        UUID variantId,
        long amountMinor,
        Long compareAtMinor,
        String currency,
        Instant effectiveFrom
) {
}
