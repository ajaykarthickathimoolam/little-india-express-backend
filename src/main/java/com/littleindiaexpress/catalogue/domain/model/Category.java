package com.littleindiaexpress.catalogue.domain.model;

import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;

import java.time.Instant;
import java.util.UUID;

public record Category(UUID id, String name, Slug slug, Instant createdAt) {

    public Category {
        if (name == null || name.isBlank()) {
            throw new InvalidCatalogueStateException("Category name is required");
        }
    }

    public static Category create(UUID id, String name, Instant now) {
        String trimmed = name == null ? null : name.trim();
        return new Category(id, trimmed, Slug.from(trimmed), now);
    }
}
