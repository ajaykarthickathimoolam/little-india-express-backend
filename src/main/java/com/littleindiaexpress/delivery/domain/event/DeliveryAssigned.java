package com.littleindiaexpress.delivery.domain.event;

import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record DeliveryAssigned(
        UUID eventId,
        Instant occurredAt,
        UUID deliveryId,
        UUID orderId,
        String orderNumber,
        UUID driverUserId,
        String driverName
) implements DomainEvent {

    public static DeliveryAssigned of(Delivery delivery) {
        return new DeliveryAssigned(
                UUID.randomUUID(),
                delivery.assignedAt(),
                delivery.id(),
                delivery.orderId(),
                delivery.orderNumber(),
                delivery.driverUserId(),
                delivery.driverName()
        );
    }

    @Override
    public String eventType() {
        return "DeliveryAssigned";
    }
}
