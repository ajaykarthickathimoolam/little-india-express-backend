package com.littleindiaexpress.inventory.domain.model;

import com.littleindiaexpress.inventory.domain.exception.InvalidInventoryStateException;

import java.time.Instant;

public record StockReservation(
        ReservationId id,
        InventoryItemId stockItemId,
        VariantId variantId,
        Quantity quantity,
        ReservationStatus status,
        String idempotencyKey,
        Instant reservedAt,
        Instant expiresAt
) {

    public static StockReservation active(
            ReservationId id,
            InventoryItemId stockItemId,
            VariantId variantId,
            Quantity quantity,
            String idempotencyKey,
            Instant reservedAt,
            Instant expiresAt
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency key is required");
        }
        return new StockReservation(
                id,
                stockItemId,
                variantId,
                quantity,
                ReservationStatus.ACTIVE,
                idempotencyKey,
                reservedAt,
                expiresAt
        );
    }

    public void assertCommittable() {
        if (!status.isHeld()) {
            throw new InvalidInventoryStateException(
                    "Reservation " + id.value() + " is " + status.name().toLowerCase() + " and can no longer be committed");
        }
    }

    public boolean isExpiredAt(Instant now) {
        return status == ReservationStatus.ACTIVE && !expiresAt.isAfter(now);
    }
}
