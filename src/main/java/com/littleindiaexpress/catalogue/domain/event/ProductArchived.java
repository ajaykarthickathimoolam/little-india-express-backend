package com.littleindiaexpress.catalogue.domain.event;

import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ProductArchived(
        UUID eventId,
        Instant occurredAt,
        UUID productId,
        String slug
) implements DomainEvent {

    @Override
    public String eventType() {
        return "ProductArchived";
    }
}
