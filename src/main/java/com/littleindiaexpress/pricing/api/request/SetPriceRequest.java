package com.littleindiaexpress.pricing.api.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;

public record SetPriceRequest(
        @Positive @Max(100_000_00) long amountMinor,
        @Positive @Max(100_000_00) Long compareAtMinor
) {
}
