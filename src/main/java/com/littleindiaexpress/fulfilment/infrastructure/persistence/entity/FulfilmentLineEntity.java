package com.littleindiaexpress.fulfilment.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(schema = "fulfilment", name = "fulfilment_lines")
public class FulfilmentLineEntity {

    @Id
    private UUID id;

    @Column(name = "fulfilment_id", nullable = false)
    private UUID fulfilmentId;

    @Column(name = "variant_id", nullable = false)
    private UUID variantId;

    @Column(nullable = false, length = 40)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 120)
    private String productName;

    @Column(name = "variant_label", nullable = false, length = 60)
    private String variantLabel;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private boolean picked;

    protected FulfilmentLineEntity() {
    }

    public FulfilmentLineEntity(
            UUID id,
            UUID fulfilmentId,
            UUID variantId,
            String sku,
            String productName,
            String variantLabel,
            int quantity,
            boolean picked
    ) {
        this.id = id;
        this.fulfilmentId = fulfilmentId;
        this.variantId = variantId;
        this.sku = sku;
        this.productName = productName;
        this.variantLabel = variantLabel;
        this.quantity = quantity;
        this.picked = picked;
    }

    public UUID getId() {
        return id;
    }

    public UUID getFulfilmentId() {
        return fulfilmentId;
    }

    public UUID getVariantId() {
        return variantId;
    }

    public String getSku() {
        return sku;
    }

    public String getProductName() {
        return productName;
    }

    public String getVariantLabel() {
        return variantLabel;
    }

    public int getQuantity() {
        return quantity;
    }

    public boolean isPicked() {
        return picked;
    }
}
