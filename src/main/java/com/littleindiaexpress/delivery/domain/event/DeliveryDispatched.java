package com.littleindiaexpress.delivery.domain.event;

import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record DeliveryDispatched(
        UUID eventId,
        Instant occurredAt,
        UUID deliveryId,
        UUID orderId,
        String orderNumber,
        String driverName
) implements DomainEvent {

    public static DeliveryDispatched of(Delivery delivery) {
        return new DeliveryDispatched(
                UUID.randomUUID(),
                delivery.dispatchedAt(),
                delivery.id(),
                delivery.orderId(),
                delivery.orderNumber(),
                delivery.driverName()
        );
    }

    @Override
    public String eventType() {
        return "DeliveryDispatched";
    }
}
