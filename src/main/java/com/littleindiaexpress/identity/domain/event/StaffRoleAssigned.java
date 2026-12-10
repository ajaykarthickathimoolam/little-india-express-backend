package com.littleindiaexpress.identity.domain.event;

import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record StaffRoleAssigned(
        UUID eventId,
        Instant occurredAt,
        UUID userId,
        String email,
        String roleName,
        UUID actorUserId
) implements DomainEvent {

    public static StaffRoleAssigned of(UUID userId, String email, String roleName, UUID actorUserId, Instant at) {
        return new StaffRoleAssigned(UUID.randomUUID(), at, userId, email, roleName, actorUserId);
    }

    @Override
    public String eventType() {
        return "StaffRoleAssigned";
    }
}
