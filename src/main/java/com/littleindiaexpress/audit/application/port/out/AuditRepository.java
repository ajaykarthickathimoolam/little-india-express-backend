package com.littleindiaexpress.audit.application.port.out;

import com.littleindiaexpress.audit.application.dto.AuditEntryResponse;
import com.littleindiaexpress.shared.application.event.OutboxMessage;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface AuditRepository {

    boolean alreadyApplied(UUID eventId);

    void markApplied(UUID eventId, String eventType, Instant at);

    void insertEntry(
            UUID id,
            UUID sourceEventId,
            String eventType,
            String action,
            UUID actorUserId,
            String aggregateType,
            String aggregateId,
            String summary,
            String metadata,
            Instant occurredAt,
            Instant recordedAt
    );

    List<AuditEntryResponse> findRecent(String action, int limit);

    List<OutboxMessage> findHistory(Set<String> eventTypes, int limit);
}
