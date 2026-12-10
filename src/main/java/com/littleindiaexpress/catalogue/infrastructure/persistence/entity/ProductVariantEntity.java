package com.littleindiaexpress.catalogue.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "catalogue", name = "product_variants")
public class ProductVariantEntity {

    @Id
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(nullable = false, unique = true, length = 40)
    private String sku;

    @Column(nullable = false, length = 60)
    private String label;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ProductVariantEntity() {
    }

    public ProductVariantEntity(UUID id, UUID productId, String sku, String label, Instant createdAt) {
        this.id = id;
        this.productId = productId;
        this.sku = sku;
        this.label = label;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getProductId() {
        return productId;
    }

    public String getSku() {
        return sku;
    }

    public String getLabel() {
        return label;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
