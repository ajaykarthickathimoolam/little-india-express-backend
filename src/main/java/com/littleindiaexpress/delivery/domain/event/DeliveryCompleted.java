package com.littleindiaexpress.delivery.domain.event;

import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record DeliveryCompleted(
        UUID eventId,
        Instant occurredAt,
        UUID deliveryId,
        UUID orderId,
        String orderNumber
) implements DomainEvent {

    public static DeliveryCompleted of(Delivery delivery) {
        return new DeliveryCompleted(
                UUID.randomUUID(),
                delivery.completedAt(),
                delivery.id(),
                delivery.orderId(),
                delivery.orderNumber()
        );
    }

    @Override
    public String eventType() {
        return "DeliveryCompleted";
    }
}
