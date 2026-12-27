package com.littleindiaexpress.catalogue.application.dto;

import java.util.List;
import java.util.UUID;

public record ProductResponse(
        UUID productId,
        UUID categoryId,
        String name,
        String slug,
        String description,
        String imageUrl,
        String status,
        List<VariantResponse> variants,
        List<ComboItemResponse> comboItems
) {
}
