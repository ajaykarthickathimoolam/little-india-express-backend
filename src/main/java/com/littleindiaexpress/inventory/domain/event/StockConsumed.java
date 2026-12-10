package com.littleindiaexpress.inventory.domain.event;

import com.littleindiaexpress.inventory.domain.model.StockReservation;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record StockConsumed(
        UUID eventId,
        Instant occurredAt,
        UUID variantId,
        int quantity,
        UUID reservationId,
        String reason
) implements DomainEvent {

    public static StockConsumed of(StockReservation reservation, String reason, Instant occurredAt) {
        return new StockConsumed(
                UUID.randomUUID(),
                occurredAt,
                reservation.variantId().value(),
                reservation.quantity().value(),
                reservation.id().value(),
                reason
        );
    }

    @Override
    public String eventType() {
        return "StockConsumed";
    }
}
