package com.littleindiaexpress.catalogue.domain.model;

import com.littleindiaexpress.catalogue.domain.event.ProductPublished;
import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;
import com.littleindiaexpress.catalogue.domain.exception.ProductNotPublishableException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class Product {

    private final UUID id;
    private final UUID categoryId;
    private final String name;
    private final Slug slug;
    private final String description;
    private String imageUrl;
    private final Instant createdAt;
    private final List<ProductVariant> variants;
    private ProductStatus status;
    private Instant updatedAt;

    private Product(
            UUID id,
            UUID categoryId,
            String name,
            Slug slug,
            String description,
            String imageUrl,
            ProductStatus status,
            List<ProductVariant> variants,
            Instant createdAt,
            Instant updatedAt
    ) {
        if (name == null || name.isBlank()) {
            throw new InvalidCatalogueStateException("Product name is required");
        }
        if (categoryId == null) {
            throw new InvalidCatalogueStateException("Product category is required");
        }
        this.id = id;
        this.categoryId = categoryId;
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.imageUrl = imageUrl;
        this.status = status;
        this.variants = new ArrayList<>(variants);
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Product draft(UUID id, UUID categoryId, String name, String description, String imageUrl, Instant now) {
        String trimmed = name == null ? null : name.trim();
        return new Product(
                id,
                categoryId,
                trimmed,
                Slug.from(trimmed),
                blankToNull(description),
                blankToNull(imageUrl),
                ProductStatus.DRAFT,
                List.of(),
                now,
                now
        );
    }

    public static Product restore(
            UUID id,
            UUID categoryId,
            String name,
            Slug slug,
            String description,
            String imageUrl,
            ProductStatus status,
            List<ProductVariant> variants,
            Instant createdAt,
            Instant updatedAt
    ) {
        return new Product(id, categoryId, name, slug, description, imageUrl, status, variants, createdAt, updatedAt);
    }

    public ProductVariant addVariant(UUID variantId, Sku sku, String label, Instant now) {
        if (status == ProductStatus.ARCHIVED) {
            throw new InvalidCatalogueStateException("An archived product cannot get new variants");
        }
        boolean duplicate = variants.stream().anyMatch(variant -> variant.sku().equals(sku));
        if (duplicate) {
            throw new InvalidCatalogueStateException("This product already has SKU " + sku.value());
        }
        ProductVariant variant = new ProductVariant(variantId, id, sku, label == null ? null : label.trim(), now);
        variants.add(variant);
        updatedAt = now;
        return variant;
    }

    public ProductPublished publish(Instant now) {
        if (status == ProductStatus.ARCHIVED) {
            throw new ProductNotPublishableException("An archived product cannot be published");
        }
        if (status == ProductStatus.PUBLISHED) {
            throw new ProductNotPublishableException("This product is already published");
        }
        if (variants.isEmpty()) {
            throw new ProductNotPublishableException("Add at least one pack size before publishing");
        }
        status = ProductStatus.PUBLISHED;
        updatedAt = now;
        return new ProductPublished(
                UUID.randomUUID(),
                now,
                id,
                slug.value(),
                variants.stream().map(ProductVariant::id).toList()
        );
    }

    public void archive(Instant now) {
        if (status == ProductStatus.ARCHIVED) {
            throw new InvalidCatalogueStateException("This product is already archived");
        }
        status = ProductStatus.ARCHIVED;
        updatedAt = now;
    }

    public void replaceImage(String nextImageUrl, Instant now) {
        if (status == ProductStatus.ARCHIVED) {
            throw new InvalidCatalogueStateException("An archived product cannot get a new photo");
        }
        this.imageUrl = blankToNull(nextImageUrl);
        updatedAt = now;
    }

    public UUID id() {
        return id;
    }

    public UUID categoryId() {
        return categoryId;
    }

    public String name() {
        return name;
    }

    public Slug slug() {
        return slug;
    }

    public String description() {
        return description;
    }

    public String imageUrl() {
        return imageUrl;
    }

    public ProductStatus status() {
        return status;
    }

    public List<ProductVariant> variants() {
        return Collections.unmodifiableList(variants);
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
