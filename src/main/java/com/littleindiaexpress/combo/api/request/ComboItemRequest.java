package com.littleindiaexpress.combo.api.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ComboItemRequest(
        @NotNull UUID variantId,
        @Min(1) int quantity
) {
}
