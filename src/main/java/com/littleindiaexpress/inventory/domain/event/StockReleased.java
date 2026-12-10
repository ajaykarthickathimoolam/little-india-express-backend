package com.littleindiaexpress.inventory.domain.event;

import com.littleindiaexpress.inventory.domain.model.ReservationStatus;
import com.littleindiaexpress.inventory.domain.model.StockReservation;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record StockReleased(
        UUID eventId,
        Instant occurredAt,
        UUID variantId,
        int quantity,
        UUID reservationId,
        String outcome,
        String reason
) implements DomainEvent {

    public static StockReleased of(StockReservation reservation, ReservationStatus outcome, String reason, Instant occurredAt) {
        return new StockReleased(
                UUID.randomUUID(),
                occurredAt,
                reservation.variantId().value(),
                reservation.quantity().value(),
                reservation.id().value(),
                outcome.name(),
                reason
        );
    }

    @Override
    public String eventType() {
        return "StockReleased";
    }
}
