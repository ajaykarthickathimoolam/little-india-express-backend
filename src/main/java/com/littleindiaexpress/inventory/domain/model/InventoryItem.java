package com.littleindiaexpress.inventory.domain.model;

import com.littleindiaexpress.inventory.domain.event.StockReserved;
import com.littleindiaexpress.inventory.domain.exception.InsufficientStockException;
import com.littleindiaexpress.inventory.domain.exception.InvalidInventoryStateException;

import java.time.Instant;
import java.util.UUID;

public final class InventoryItem {

    private final InventoryItemId id;
    private final VariantId variantId;
    private final Quantity onHand;
    private final Quantity reserved;
    private final Quantity safetyStock;

    private InventoryItem(
            InventoryItemId id,
            VariantId variantId,
            Quantity onHand,
            Quantity reserved,
            Quantity safetyStock
    ) {
        this.id = id;
        this.variantId = variantId;
        this.onHand = onHand;
        this.reserved = reserved;
        this.safetyStock = safetyStock;
    }

    public static InventoryItem receive(
            InventoryItemId id,
            VariantId variantId,
            Quantity onHand,
            Quantity safetyStock
    ) {
        if (!onHand.isPositive()) {
            throw new InvalidInventoryStateException("Received quantity must be positive");
        }
        if (onHand.isLessThan(safetyStock)) {
            throw new InvalidInventoryStateException("On-hand quantity cannot be below safety stock");
        }
        return new InventoryItem(id, variantId, onHand, Quantity.zero(), safetyStock);
    }

    public static InventoryItem restore(
            InventoryItemId id,
            VariantId variantId,
            Quantity onHand,
            Quantity reserved,
            Quantity safetyStock
    ) {
        return new InventoryItem(id, variantId, onHand, reserved, safetyStock);
    }

    public Quantity available() {
        return Quantity.of(onHand.value() - reserved.value() - safetyStock.value());
    }

    public ReservationDraft planReservation(
            Quantity quantity,
            String idempotencyKey,
            Instant reservedAt,
            Instant expiresAt
    ) {
        if (!quantity.isPositive()) {
            throw new InvalidInventoryStateException("Reservation quantity must be positive");
        }
        Quantity available = available();
        if (available.isLessThan(quantity)) {
            throw new InsufficientStockException(variantId, quantity, available);
        }
        ReservationId reservationId = new ReservationId(UUID.randomUUID());
        StockReservation reservation = StockReservation.active(
                reservationId,
                id,
                variantId,
                quantity,
                idempotencyKey,
                reservedAt,
                expiresAt
        );
        InventoryMovement movement = InventoryMovement.reservation(
                new MovementId(UUID.randomUUID()),
                id,
                variantId,
                quantity,
                reservationId,
                reservedAt
        );
        StockReserved event = StockReserved.of(variantId, quantity, reservationId, reservedAt);
        return new ReservationDraft(reservation, movement, event);
    }

    public InventoryItemId id() {
        return id;
    }

    public VariantId variantId() {
        return variantId;
    }

    public Quantity onHand() {
        return onHand;
    }

    public Quantity reserved() {
        return reserved;
    }

    public Quantity safetyStock() {
        return safetyStock;
    }
}
