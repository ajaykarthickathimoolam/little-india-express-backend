package com.littleindiaexpress.catalogue.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "catalogue", name = "combo_items")
public class ComboItemEntity {

    @Id
    private UUID id;

    @Column(name = "combo_product_id", nullable = false)
    private UUID comboProductId;

    @Column(name = "component_variant_id", nullable = false)
    private UUID componentVariantId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ComboItemEntity() {
    }

    public ComboItemEntity(UUID id, UUID comboProductId, UUID componentVariantId, int quantity, Instant createdAt) {
        this.id = id;
        this.comboProductId = comboProductId;
        this.componentVariantId = componentVariantId;
        this.quantity = quantity;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getComboProductId() {
        return comboProductId;
    }

    public UUID getComponentVariantId() {
        return componentVariantId;
    }

    public int getQuantity() {
        return quantity;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
