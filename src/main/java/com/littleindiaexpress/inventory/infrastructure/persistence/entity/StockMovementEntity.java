package com.littleindiaexpress.inventory.infrastructure.persistence.entity;

import com.littleindiaexpress.inventory.domain.model.MovementType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "inventory", name = "stock_movements")
public class StockMovementEntity {

    @Id
    private UUID id;

    @Column(name = "stock_item_id", nullable = false)
    private UUID stockItemId;

    @Column(name = "variant_id", nullable = false)
    private UUID variantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 32)
    private MovementType movementType;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "reservation_id")
    private UUID reservationId;

    @Column(length = 255)
    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected StockMovementEntity() {
    }

    public StockMovementEntity(
            UUID id,
            UUID stockItemId,
            UUID variantId,
            MovementType movementType,
            int quantity,
            UUID reservationId,
            String reason,
            Instant occurredAt
    ) {
        this.id = id;
        this.stockItemId = stockItemId;
        this.variantId = variantId;
        this.movementType = movementType;
        this.quantity = quantity;
        this.reservationId = reservationId;
        this.reason = reason;
        this.occurredAt = occurredAt;
    }
}
