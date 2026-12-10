package com.littleindiaexpress.inventory.domain.event;

import com.littleindiaexpress.inventory.domain.model.Quantity;
import com.littleindiaexpress.inventory.domain.model.ReservationId;
import com.littleindiaexpress.inventory.domain.model.VariantId;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record StockReserved(
        UUID eventId,
        Instant occurredAt,
        UUID variantId,
        int quantity,
        UUID reservationId
) implements DomainEvent {

    public static StockReserved of(VariantId variantId, Quantity quantity, ReservationId reservationId, Instant occurredAt) {
        return new StockReserved(
                UUID.randomUUID(),
                occurredAt,
                variantId.value(),
                quantity.value(),
                reservationId.value()
        );
    }

    @Override
    public String eventType() {
        return "StockReserved";
    }
}
