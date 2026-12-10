package com.littleindiaexpress.fulfilment.domain.event;

import com.littleindiaexpress.fulfilment.domain.model.Fulfilment;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record OrderPacked(
        UUID eventId,
        Instant occurredAt,
        UUID fulfilmentId,
        UUID orderId,
        String orderNumber
) implements DomainEvent {

    public static OrderPacked of(Fulfilment fulfilment, Instant occurredAt) {
        return new OrderPacked(
                UUID.randomUUID(),
                occurredAt,
                fulfilment.id(),
                fulfilment.orderId(),
                fulfilment.orderNumber()
        );
    }

    @Override
    public String eventType() {
        return "OrderPacked";
    }
}
