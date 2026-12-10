package com.littleindiaexpress.catalogue.domain.model;

import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;

public record Sku(String value) {

    public Sku {
        if (value == null || !value.matches("^[A-Z0-9][A-Z0-9-]{2,39}$")) {
            throw new InvalidCatalogueStateException(
                    "SKU must be 3 to 40 letters, digits or dashes, starting with a letter or digit");
        }
    }

    public static Sku of(String raw) {
        if (raw == null) {
            throw new InvalidCatalogueStateException("SKU is required");
        }
        return new Sku(raw.trim().toUpperCase());
    }
}
