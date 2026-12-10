package com.littleindiaexpress.inventory.api.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.util.UUID;

public record ReceiveStockRequest(
        @NotNull UUID variantId,
        @NotNull @Positive Integer onHandQuantity,
        @NotNull @PositiveOrZero Integer safetyStockQuantity
) {
}
