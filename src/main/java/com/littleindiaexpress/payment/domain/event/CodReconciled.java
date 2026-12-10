package com.littleindiaexpress.payment.domain.event;

import com.littleindiaexpress.payment.domain.model.CodReconciliation;
import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record CodReconciled(
        UUID eventId,
        Instant occurredAt,
        UUID paymentId,
        UUID orderId,
        String outcome,
        long expectedMinor,
        long actualMinor,
        String currency
) implements DomainEvent {

    public static CodReconciled of(Payment payment, CodReconciliation reconciliation) {
        return new CodReconciled(
                UUID.randomUUID(),
                reconciliation.reconciledAt(),
                payment.id(),
                payment.orderId(),
                reconciliation.outcome(),
                reconciliation.expected().amountMinor(),
                reconciliation.actual().amountMinor(),
                reconciliation.expected().currency()
        );
    }

    @Override
    public String eventType() {
        return "CodReconciled";
    }
}
