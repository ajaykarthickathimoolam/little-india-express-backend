package com.littleindiaexpress.catalogue.domain.model;

import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;

import java.time.Instant;
import java.util.UUID;

public record ProductVariant(UUID id, UUID productId, Sku sku, String label, Instant createdAt) {

    public ProductVariant {
        if (label == null || label.isBlank()) {
            throw new InvalidCatalogueStateException("Pack size or variant label is required");
        }
    }
}
