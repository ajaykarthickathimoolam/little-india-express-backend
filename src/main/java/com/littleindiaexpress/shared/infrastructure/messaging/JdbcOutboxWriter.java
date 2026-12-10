package com.littleindiaexpress.shared.infrastructure.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.domain.DomainEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;

@Repository
public class JdbcOutboxWriter implements OutboxWriter {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcOutboxWriter(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void append(DomainEvent event, String aggregateType, String aggregateId) {
        jdbcTemplate.update(
                """
                INSERT INTO shared.outbox_events
                    (id, aggregate_type, aggregate_id, event_type, payload, occurred_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                event.eventId(),
                aggregateType,
                aggregateId,
                event.eventType(),
                payload(event),
                Timestamp.from(event.occurredAt())
        );
    }

    private String payload(DomainEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize " + event.eventType(), exception);
        }
    }
}
