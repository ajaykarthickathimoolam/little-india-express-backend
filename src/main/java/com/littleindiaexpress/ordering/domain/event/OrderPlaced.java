package com.littleindiaexpress.ordering.domain.event;

import com.littleindiaexpress.ordering.domain.model.Order;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderPlaced(
        UUID eventId,
        Instant occurredAt,
        UUID orderId,
        String orderNumber,
        UUID customerId,
        long totalMinor,
        String currency,
        List<Line> lines
) implements DomainEvent {

    public record Line(UUID variantId, int quantity, long unitPriceMinor) {
    }

    public static OrderPlaced of(Order order) {
        return new OrderPlaced(
                UUID.randomUUID(),
                order.placedAt(),
                order.id(),
                order.orderNumber(),
                order.customerId(),
                order.total().amountMinor(),
                order.total().currency(),
                order.lines().stream()
                        .map(line -> new Line(line.variantId(), line.quantity(), line.unitPrice().amountMinor()))
                        .toList()
        );
    }

    @Override
    public String eventType() {
        return "OrderPlaced";
    }
}
