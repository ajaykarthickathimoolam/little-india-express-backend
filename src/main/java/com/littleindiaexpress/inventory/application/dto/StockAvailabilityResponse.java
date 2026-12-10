package com.littleindiaexpress.inventory.application.dto;

import java.util.UUID;

public record StockAvailabilityResponse(
        UUID stockItemId,
        UUID variantId,
        int onHandQuantity,
        int reservedQuantity,
        int safetyStockQuantity,
        int availableQuantity
) {
}
