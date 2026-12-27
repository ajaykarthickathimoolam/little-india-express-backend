package com.littleindiaexpress.catalogue.domain.model;

import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;

import java.time.Instant;
import java.util.UUID;

public record ComboItem(
        UUID id,
        UUID comboProductId,
        UUID componentVariantId,
        int quantity,
        Instant createdAt
) {

    public ComboItem {
        if (comboProductId == null || componentVariantId == null) {
            throw new InvalidCatalogueStateException("A combo item needs a combo and a pack");
        }
        if (quantity < 1) {
            throw new InvalidCatalogueStateException("Combo item quantity must be at least 1");
        }
    }
}
