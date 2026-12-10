package com.littleindiaexpress.catalogue.domain.event;

import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ProductPublished(
        UUID eventId,
        Instant occurredAt,
        UUID productId,
        String slug,
        List<UUID> variantIds
) implements DomainEvent {

    @Override
    public String eventType() {
        return "ProductPublished";
    }
}
