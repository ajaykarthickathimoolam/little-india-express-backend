package com.littleindiaexpress.delivery.domain.event;

import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record DeliveryFailed(
        UUID eventId,
        Instant occurredAt,
        UUID deliveryId,
        UUID orderId,
        String orderNumber,
        String reason
) implements DomainEvent {

    public static DeliveryFailed of(Delivery delivery) {
        return new DeliveryFailed(
                UUID.randomUUID(),
                delivery.completedAt(),
                delivery.id(),
                delivery.orderId(),
                delivery.orderNumber(),
                delivery.failureReason()
        );
    }

    @Override
    public String eventType() {
        return "DeliveryFailed";
    }
}
