package com.littleindiaexpress.payment.domain.event;

import com.littleindiaexpress.payment.domain.model.CodCollection;
import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record CodCollectionRecorded(
        UUID eventId,
        Instant occurredAt,
        UUID paymentId,
        UUID orderId,
        UUID deliveryId,
        long amountMinor,
        String currency
) implements DomainEvent {

    public static CodCollectionRecorded of(Payment payment, CodCollection collection) {
        return new CodCollectionRecorded(
                UUID.randomUUID(),
                collection.collectedAt(),
                payment.id(),
                payment.orderId(),
                collection.deliveryId(),
                collection.amount().amountMinor(),
                collection.amount().currency()
        );
    }

    @Override
    public String eventType() {
        return "CodCollectionRecorded";
    }
}
