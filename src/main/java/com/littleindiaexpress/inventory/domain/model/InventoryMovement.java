package com.littleindiaexpress.inventory.domain.model;

import java.time.Instant;

public record InventoryMovement(
        MovementId id,
        InventoryItemId stockItemId,
        VariantId variantId,
        MovementType type,
        Quantity quantity,
        ReservationId reservationId,
        String reason,
        Instant occurredAt
) {

    public static InventoryMovement receipt(
            MovementId id,
            InventoryItemId stockItemId,
            VariantId variantId,
            Quantity quantity,
            Instant occurredAt
    ) {
        return new InventoryMovement(
                id,
                stockItemId,
                variantId,
                MovementType.RECEIPT,
                quantity,
                null,
                "Initial receipt",
                occurredAt
        );
    }

    public static InventoryMovement reservation(
            MovementId id,
            InventoryItemId stockItemId,
            VariantId variantId,
            Quantity quantity,
            ReservationId reservationId,
            Instant occurredAt
    ) {
        return new InventoryMovement(
                id,
                stockItemId,
                variantId,
                MovementType.RESERVATION,
                quantity,
                reservationId,
                "Checkout reservation",
                occurredAt
        );
    }

    public static InventoryMovement release(
            MovementId id,
            StockReservation reservation,
            String reason,
            Instant occurredAt
    ) {
        return new InventoryMovement(
                id,
                reservation.stockItemId(),
                reservation.variantId(),
                MovementType.RELEASE,
                reservation.quantity(),
                reservation.id(),
                reason,
                occurredAt
        );
    }

    public static InventoryMovement sale(
            MovementId id,
            StockReservation reservation,
            String reason,
            Instant occurredAt
    ) {
        return new InventoryMovement(
                id,
                reservation.stockItemId(),
                reservation.variantId(),
                MovementType.SALE,
                reservation.quantity(),
                reservation.id(),
                reason,
                occurredAt
        );
    }

    public static InventoryMovement adjustment(
            MovementId id,
            InventoryItemId stockItemId,
            VariantId variantId,
            Quantity quantity,
            String reason,
            Instant occurredAt
    ) {
        return new InventoryMovement(
                id,
                stockItemId,
                variantId,
                MovementType.ADJUSTMENT,
                quantity,
                null,
                reason,
                occurredAt
        );
    }
}
