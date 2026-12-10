package com.littleindiaexpress.ordering.domain.event;

import com.littleindiaexpress.ordering.domain.model.OrderStatusChange;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record OrderStatusChanged(
        UUID eventId,
        Instant occurredAt,
        UUID orderId,
        String orderNumber,
        String fromStatus,
        String toStatus,
        String reason
) implements DomainEvent {

    public static OrderStatusChanged of(String orderNumber, OrderStatusChange change) {
        return new OrderStatusChanged(
                UUID.randomUUID(),
                change.changedAt(),
                change.orderId(),
                orderNumber,
                change.from().name(),
                change.to().name(),
                change.reason()
        );
    }

    @Override
    public String eventType() {
        return switch (toStatus) {
            case "CONFIRMED" -> "OrderConfirmed";
            case "CANCELLED" -> "OrderCancelled";
            default -> "OrderStatusChanged";
        };
    }
}
