package com.littleindiaexpress.inventory.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ReserveStockRequest(
        @NotNull UUID variantId,
        @NotNull @Positive Integer quantity,
        @NotBlank @Size(max = 128) String idempotencyKey
) {
}
