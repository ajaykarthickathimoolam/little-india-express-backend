package com.littleindiaexpress.pricing.domain.event;

import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record PriceChanged(
        UUID eventId,
        Instant occurredAt,
        UUID priceListId,
        UUID variantId,
        Long previousAmountMinor,
        long newAmountMinor,
        String currency
) implements DomainEvent {

    @Override
    public String eventType() {
        return "PriceChanged";
    }
}
