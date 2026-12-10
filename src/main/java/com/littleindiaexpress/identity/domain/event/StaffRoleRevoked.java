package com.littleindiaexpress.identity.domain.event;

import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record StaffRoleRevoked(
        UUID eventId,
        Instant occurredAt,
        UUID userId,
        String email,
        String roleName,
        UUID actorUserId
) implements DomainEvent {

    public static StaffRoleRevoked of(UUID userId, String email, String roleName, UUID actorUserId, Instant at) {
        return new StaffRoleRevoked(UUID.randomUUID(), at, userId, email, roleName, actorUserId);
    }

    @Override
    public String eventType() {
        return "StaffRoleRevoked";
    }
}
