package com.littleindiaexpress.payment.domain.event;

import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record PaymentAuthorized(
        UUID eventId,
        Instant occurredAt,
        UUID paymentId,
        UUID orderId,
        String orderNumber,
        long amountMinor,
        String currency
) implements DomainEvent {

    public static PaymentAuthorized of(Payment payment) {
        return new PaymentAuthorized(
                UUID.randomUUID(),
                payment.updatedAt(),
                payment.id(),
                payment.orderId(),
                payment.orderNumber(),
                payment.amountDue().amountMinor(),
                payment.amountDue().currency()
        );
    }

    @Override
    public String eventType() {
        return "PaymentAuthorized";
    }
}
