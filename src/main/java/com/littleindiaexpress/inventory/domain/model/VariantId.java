package com.littleindiaexpress.inventory.domain.model;

import java.util.UUID;

public record VariantId(UUID value) {

    public VariantId {
        if (value == null) {
            throw new IllegalArgumentException("Variant id is required");
        }
    }
}
