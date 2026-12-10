package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.event.OutboxMessage;
import com.littleindiaexpress.shared.application.event.OutboxReader;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Repository
public class JdbcOutboxReader implements OutboxReader {

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public JdbcOutboxReader(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @Override
    public List<OutboxMessage> claimUnpublished(int limit) {
        return jdbcTemplate.query(
                """
                SELECT id, aggregate_type, aggregate_id, event_type, payload, occurred_at
                FROM shared.outbox_events
                WHERE published_at IS NULL
                ORDER BY occurred_at
                LIMIT ?
                """,
                (rs, rowNum) -> new OutboxMessage(
                        (UUID) rs.getObject("id"),
                        rs.getString("aggregate_type"),
                        rs.getString("aggregate_id"),
                        rs.getString("event_type"),
                        rs.getString("payload"),
                        rs.getTimestamp("occurred_at").toInstant()
                ),
                Math.max(limit, 1)
        );
    }

    @Override
    public void markPublished(UUID eventId) {
        jdbcTemplate.update(
                """
                UPDATE shared.outbox_events
                SET published_at = ?
                WHERE id = ? AND published_at IS NULL
                """,
                Timestamp.from(clock.instant()),
                eventId
        );
    }
}
