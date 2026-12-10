package com.littleindiaexpress.audit.infrastructure.persistence;

import com.littleindiaexpress.audit.application.dto.AuditEntryResponse;
import com.littleindiaexpress.audit.application.port.out.AuditRepository;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class JdbcAuditRepository implements AuditRepository {

    private final JdbcTemplate jdbc;

    public JdbcAuditRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean alreadyApplied(UUID eventId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit.applied_events WHERE event_id = ?",
                Integer.class,
                eventId
        );
        return count != null && count > 0;
    }

    @Override
    public void markApplied(UUID eventId, String eventType, Instant at) {
        jdbc.update(
                """
                INSERT INTO audit.applied_events (event_id, event_type, applied_at)
                VALUES (?, ?, ?)
                ON CONFLICT (event_id) DO NOTHING
                """,
                eventId,
                eventType,
                Timestamp.from(at)
        );
    }

    @Override
    public void insertEntry(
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
    ) {
        jdbc.update(
                """
                INSERT INTO audit.audit_entries
                    (id, source_event_id, event_type, action, actor_user_id, aggregate_type, aggregate_id,
                     summary, metadata, occurred_at, recorded_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (source_event_id) DO NOTHING
                """,
                id,
                sourceEventId,
                eventType,
                action,
                actorUserId,
                aggregateType,
                aggregateId,
                summary,
                metadata,
                Timestamp.from(occurredAt),
                Timestamp.from(recordedAt)
        );
    }

    @Override
    public List<AuditEntryResponse> findRecent(String action, int limit) {
        if (action == null || action.isBlank()) {
            return jdbc.query(
                    """
                    SELECT id, source_event_id, event_type, action, actor_user_id, aggregate_type, aggregate_id,
                           summary, occurred_at
                    FROM audit.audit_entries
                    ORDER BY occurred_at DESC
                    LIMIT ?
                    """,
                    this::mapEntry,
                    limit
            );
        }
        return jdbc.query(
                """
                SELECT id, source_event_id, event_type, action, actor_user_id, aggregate_type, aggregate_id,
                       summary, occurred_at
                FROM audit.audit_entries
                WHERE action = ?
                ORDER BY occurred_at DESC
                LIMIT ?
                """,
                this::mapEntry,
                action.trim().toUpperCase(),
                limit
        );
    }

    @Override
    public List<OutboxMessage> findHistory(Set<String> eventTypes, int limit) {
        if (eventTypes.isEmpty()) {
            return List.of();
        }
        String placeholders = eventTypes.stream().map(t -> "?").collect(Collectors.joining(","));
        List<Object> args = new ArrayList<>(eventTypes);
        args.add(limit);
        return jdbc.query(
                """
                SELECT id, aggregate_type, aggregate_id, event_type, payload, occurred_at
                FROM shared.outbox_events
                WHERE event_type IN (%s)
                ORDER BY occurred_at
                LIMIT ?
                """.formatted(placeholders),
                (rs, rowNum) -> new OutboxMessage(
                        (UUID) rs.getObject("id"),
                        rs.getString("aggregate_type"),
                        rs.getString("aggregate_id"),
                        rs.getString("event_type"),
                        rs.getString("payload"),
                        rs.getTimestamp("occurred_at").toInstant()
                ),
                args.toArray()
        );
    }

    private AuditEntryResponse mapEntry(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new AuditEntryResponse(
                (UUID) rs.getObject("id"),
                (UUID) rs.getObject("source_event_id"),
                rs.getString("event_type"),
                rs.getString("action"),
                (UUID) rs.getObject("actor_user_id"),
                rs.getString("aggregate_type"),
                rs.getString("aggregate_id"),
                rs.getString("summary"),
                rs.getTimestamp("occurred_at").toInstant()
        );
    }
}
