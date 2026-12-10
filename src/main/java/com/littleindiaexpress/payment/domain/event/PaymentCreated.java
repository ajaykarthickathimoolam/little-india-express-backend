package com.littleindiaexpress.payment.domain.event;

import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record PaymentCreated(
        UUID eventId,
        Instant occurredAt,
        UUID paymentId,
        UUID orderId,
        String orderNumber,
        String method,
        long amountDueMinor,
        String currency
) implements DomainEvent {

    public static PaymentCreated of(Payment payment) {
        return new PaymentCreated(
                UUID.randomUUID(),
                payment.createdAt(),
                payment.id(),
                payment.orderId(),
                payment.orderNumber(),
                payment.method().name(),
                payment.amountDue().amountMinor(),
                payment.amountDue().currency()
        );
    }

    @Override
    public String eventType() {
        return "PaymentCreated";
    }
}
