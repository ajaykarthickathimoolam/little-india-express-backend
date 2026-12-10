package com.littleindiaexpress.ordering.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(schema = "ordering", name = "order_lines")
public class OrderLineEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false)
    private UUID orderId;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @Column(name = "variant_id", nullable = false)
    private UUID variantId;

    @Column(nullable = false, length = 40)
    private String sku;

    @Column(name = "product_name", nullable = false, length = 120)
    private String productName;

    @Column(name = "variant_label", nullable = false, length = 60)
    private String variantLabel;

    @Column(name = "unit_price_minor", nullable = false)
    private long unitPriceMinor;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total_minor", nullable = false)
    private long lineTotalMinor;

    @Column(name = "reservation_id", nullable = false)
    private UUID reservationId;

    protected OrderLineEntity() {
    }

    public OrderLineEntity(
            UUID id,
            UUID orderId,
            int lineNumber,
            UUID variantId,
            String sku,
            String productName,
            String variantLabel,
            long unitPriceMinor,
            int quantity,
            long lineTotalMinor,
            UUID reservationId
    ) {
        this.id = id;
        this.orderId = orderId;
        this.lineNumber = lineNumber;
        this.variantId = variantId;
        this.sku = sku;
        this.productName = productName;
        this.variantLabel = variantLabel;
        this.unitPriceMinor = unitPriceMinor;
        this.quantity = quantity;
        this.lineTotalMinor = lineTotalMinor;
        this.reservationId = reservationId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public int getLineNumber() {
        return lineNumber;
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

    public long getUnitPriceMinor() {
        return unitPriceMinor;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getLineTotalMinor() {
        return lineTotalMinor;
    }

    public UUID getReservationId() {
        return reservationId;
    }
}
