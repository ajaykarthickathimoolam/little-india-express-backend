package com.littleindiaexpress.catalogue.application.port.in;

import java.util.List;
import java.util.UUID;

public record ProductSummary(
        UUID productId,
        UUID categoryId,
        String name,
        String slug,
        String imageUrl,
        String status,
        List<UUID> variantIds
) {

    public boolean isPublished() {
        return "PUBLISHED".equals(status);
    }
}
