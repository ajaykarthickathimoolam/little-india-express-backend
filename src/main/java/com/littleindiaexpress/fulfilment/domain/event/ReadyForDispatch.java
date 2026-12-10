package com.littleindiaexpress.fulfilment.domain.event;

import com.littleindiaexpress.fulfilment.domain.model.Fulfilment;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ReadyForDispatch(
        UUID eventId,
        Instant occurredAt,
        UUID fulfilmentId,
        UUID orderId,
        String orderNumber
) implements DomainEvent {

    public static ReadyForDispatch of(Fulfilment fulfilment) {
        return new ReadyForDispatch(
                UUID.randomUUID(),
                fulfilment.readyAt(),
                fulfilment.id(),
                fulfilment.orderId(),
                fulfilment.orderNumber()
        );
    }

    @Override
    public String eventType() {
        return "ReadyForDispatch";
    }
}
