package com.littleindiaexpress.payment.domain.event;

import com.littleindiaexpress.payment.domain.model.CashHandover;
import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record CodCashHandedOver(
        UUID eventId,
        Instant occurredAt,
        UUID paymentId,
        UUID orderId,
        long amountMinor,
        String currency,
        String receivedBy
) implements DomainEvent {

    public static CodCashHandedOver of(Payment payment, CashHandover handover) {
        return new CodCashHandedOver(
                UUID.randomUUID(),
                handover.handedOverAt(),
                payment.id(),
                payment.orderId(),
                handover.amount().amountMinor(),
                handover.amount().currency(),
                handover.receivedBy()
        );
    }

    @Override
    public String eventType() {
        return "CodCashHandedOver";
    }
}
