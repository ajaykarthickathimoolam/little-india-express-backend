package com.littleindiaexpress.catalogue.application.port.in;

import java.util.UUID;

public record VariantSummary(
        UUID variantId,
        UUID productId,
        String sku,
        String label,
        String productName,
        String productStatus,
        String imageUrl
) {

    public boolean isPublished() {
        return "PUBLISHED".equals(productStatus);
    }
}
