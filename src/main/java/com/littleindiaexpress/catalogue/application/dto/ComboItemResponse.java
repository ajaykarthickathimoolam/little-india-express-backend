package com.littleindiaexpress.catalogue.application.dto;

import java.util.UUID;

public record ComboItemResponse(
        UUID variantId,
        UUID productId,
        String productName,
        String sku,
        String label,
        int quantity,
        String imageUrl,
        String categoryName
) {
}
