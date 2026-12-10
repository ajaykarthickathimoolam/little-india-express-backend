CREATE TABLE payment.cod_policies (
    id                    UUID PRIMARY KEY,
    code                  VARCHAR(32) NOT NULL,
    max_order_minor       BIGINT NOT NULL,
    allowed_regions       VARCHAR(512) NOT NULL,
    currency              VARCHAR(3) NOT NULL,
    active                BOOLEAN NOT NULL,
    CONSTRAINT uq_cod_policies_code UNIQUE (code),
    CONSTRAINT ck_cod_policies_max CHECK (max_order_minor > 0)
);

CREATE TABLE payment.payments (
    id                    UUID PRIMARY KEY,
    order_id              UUID NOT NULL,
    order_number          VARCHAR(20) NOT NULL,
    method                VARCHAR(16) NOT NULL,
    status                VARCHAR(40) NOT NULL,
    amount_due_minor      BIGINT NOT NULL,
    amount_collected_minor BIGINT,
    currency              VARCHAR(3) NOT NULL,
    region                VARCHAR(80) NOT NULL,
    version               BIGINT NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL,
    updated_at            TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_payments_order UNIQUE (order_id),
    CONSTRAINT ck_payments_method CHECK (method IN ('COD', 'ONLINE')),
    CONSTRAINT ck_payments_status CHECK (status IN (
        'PAYMENT_DUE',
        'AUTHORIZED',
        'COLLECTED_PENDING_RECONCILIATION',
        'RECONCILED',
        'DISCREPANCY'
    )),
    CONSTRAINT ck_payments_amount_due CHECK (amount_due_minor > 0)
);

CREATE INDEX idx_payments_status_updated ON payment.payments (status, updated_at DESC);
CREATE INDEX idx_payments_method_status ON payment.payments (method, status);

CREATE TABLE payment.payment_attempts (
    id              UUID PRIMARY KEY,
    payment_id      UUID NOT NULL REFERENCES payment.payments (id),
    provider        VARCHAR(32) NOT NULL,
    outcome         VARCHAR(16) NOT NULL,
    provider_ref    VARCHAR(64),
    attempted_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_payment_attempts_outcome CHECK (outcome IN ('SUCCEEDED', 'FAILED'))
);

CREATE INDEX idx_payment_attempts_payment ON payment.payment_attempts (payment_id, attempted_at);

CREATE TABLE payment.cod_collections (
    id                    UUID PRIMARY KEY,
    payment_id            UUID NOT NULL REFERENCES payment.payments (id),
    delivery_id           UUID NOT NULL,
    amount_minor          BIGINT NOT NULL,
    currency              VARCHAR(3) NOT NULL,
    collected_by          UUID,
    collected_at          TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_cod_collections_payment UNIQUE (payment_id),
    CONSTRAINT ck_cod_collections_amount CHECK (amount_minor > 0)
);

CREATE TABLE payment.cash_handovers (
    id                    UUID PRIMARY KEY,
    payment_id            UUID NOT NULL REFERENCES payment.payments (id),
    amount_minor          BIGINT NOT NULL,
    currency              VARCHAR(3) NOT NULL,
    handed_over_by        UUID NOT NULL,
    received_by           VARCHAR(120) NOT NULL,
    handed_over_at        TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_cash_handovers_payment UNIQUE (payment_id),
    CONSTRAINT ck_cash_handovers_amount CHECK (amount_minor > 0)
);

CREATE TABLE payment.cod_reconciliations (
    id                    UUID PRIMARY KEY,
    payment_id            UUID NOT NULL REFERENCES payment.payments (id),
    expected_minor        BIGINT NOT NULL,
    actual_minor          BIGINT NOT NULL,
    currency              VARCHAR(3) NOT NULL,
    outcome               VARCHAR(16) NOT NULL,
    note                  VARCHAR(255),
    reconciled_by         UUID NOT NULL,
    reconciled_at         TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_cod_reconciliations_payment UNIQUE (payment_id),
    CONSTRAINT ck_cod_reconciliations_outcome CHECK (outcome IN ('MATCHED', 'SHORT', 'OVER'))
);

-- Local default: COD up to $200 for TX and NJ (and empty allow-all regions list uses max only if '*').
INSERT INTO payment.cod_policies (id, code, max_order_minor, allowed_regions, currency, active) VALUES (
    'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee',
    'DEFAULT',
    20000,
    'TX,NJ,*',
    'USD',
    TRUE
);
