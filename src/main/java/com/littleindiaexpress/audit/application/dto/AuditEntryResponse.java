package com.littleindiaexpress.audit.application.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditEntryResponse(
        UUID auditEntryId,
        UUID sourceEventId,
        String eventType,
        String action,
        UUID actorUserId,
        String aggregateType,
        String aggregateId,
        String summary,
        Instant occurredAt
) {
}
