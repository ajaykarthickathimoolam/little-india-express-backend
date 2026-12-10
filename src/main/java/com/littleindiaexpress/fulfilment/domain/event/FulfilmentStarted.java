package com.littleindiaexpress.fulfilment.domain.event;

import com.littleindiaexpress.fulfilment.domain.model.Fulfilment;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record FulfilmentStarted(
        UUID eventId,
        Instant occurredAt,
        UUID fulfilmentId,
        UUID orderId,
        String orderNumber
) implements DomainEvent {

    public static FulfilmentStarted of(Fulfilment fulfilment) {
        return new FulfilmentStarted(
                UUID.randomUUID(),
                fulfilment.startedAt(),
                fulfilment.id(),
                fulfilment.orderId(),
                fulfilment.orderNumber()
        );
    }

    @Override
    public String eventType() {
        return "FulfilmentStarted";
    }
}
