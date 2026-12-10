CREATE TABLE reporting.applied_events (
    event_id      UUID PRIMARY KEY,
    event_type    VARCHAR(64) NOT NULL,
    applied_at    TIMESTAMPTZ NOT NULL
);

CREATE TABLE reporting.order_facts (
    order_id         UUID PRIMARY KEY,
    order_number     VARCHAR(20) NOT NULL,
    customer_id      UUID,
    status           VARCHAR(32) NOT NULL,
    total_minor      BIGINT NOT NULL,
    currency         VARCHAR(3) NOT NULL,
    placed_at        TIMESTAMPTZ NOT NULL,
    confirmed_at     TIMESTAMPTZ,
    delivered_at     TIMESTAMPTZ,
    cancelled_at     TIMESTAMPTZ,
    updated_at       TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_order_facts_placed ON reporting.order_facts (placed_at DESC);
CREATE INDEX idx_order_facts_status ON reporting.order_facts (status);

CREATE TABLE reporting.payment_facts (
    payment_id              UUID PRIMARY KEY,
    order_id                UUID NOT NULL,
    order_number            VARCHAR(20) NOT NULL,
    method                  VARCHAR(16) NOT NULL,
    status                  VARCHAR(40) NOT NULL,
    amount_due_minor        BIGINT NOT NULL,
    amount_collected_minor  BIGINT,
    currency                VARCHAR(3) NOT NULL,
    reconcile_outcome       VARCHAR(16),
    created_at              TIMESTAMPTZ NOT NULL,
    updated_at              TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_payment_facts_method_status ON reporting.payment_facts (method, status);
CREATE INDEX idx_payment_facts_created ON reporting.payment_facts (created_at DESC);
