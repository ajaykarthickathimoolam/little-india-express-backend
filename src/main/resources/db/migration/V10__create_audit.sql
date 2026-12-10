CREATE TABLE audit.applied_events (
    event_id      UUID PRIMARY KEY,
    event_type    VARCHAR(64) NOT NULL,
    applied_at    TIMESTAMPTZ NOT NULL
);

CREATE TABLE audit.audit_entries (
    id                UUID PRIMARY KEY,
    source_event_id   UUID NOT NULL,
    event_type        VARCHAR(64) NOT NULL,
    action            VARCHAR(64) NOT NULL,
    actor_user_id     UUID,
    aggregate_type    VARCHAR(64) NOT NULL,
    aggregate_id      VARCHAR(64) NOT NULL,
    summary           VARCHAR(512) NOT NULL,
    metadata          TEXT NOT NULL,
    occurred_at       TIMESTAMPTZ NOT NULL,
    recorded_at       TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_audit_entries_source UNIQUE (source_event_id)
);

CREATE INDEX idx_audit_entries_occurred ON audit.audit_entries (occurred_at DESC);
CREATE INDEX idx_audit_entries_action ON audit.audit_entries (action, occurred_at DESC);
CREATE INDEX idx_audit_entries_aggregate ON audit.audit_entries (aggregate_type, aggregate_id);
