package com.littleindiaexpress.pricing.application.port.in;

import java.time.Instant;
import java.util.UUID;

public record PriceResponse(UUID variantId, long amountMinor, String currency, Instant effectiveFrom) {
}
