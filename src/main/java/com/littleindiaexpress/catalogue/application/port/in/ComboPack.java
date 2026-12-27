package com.littleindiaexpress.catalogue.application.port.in;

import java.util.List;
import java.util.UUID;

public record ComboPack(
        UUID productId,
        UUID categoryId,
        String name,
        String slug,
        String description,
        String status,
        UUID variantId,
        String sku,
        String packLabel,
        List<ComboLine> items
) {
    public record ComboLine(
            UUID variantId,
            UUID productId,
            String productName,
            String sku,
            String label,
            int quantity
    ) {
    }
}
