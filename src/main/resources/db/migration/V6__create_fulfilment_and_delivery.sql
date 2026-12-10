CREATE TABLE fulfilment.fulfilments (
    id              UUID PRIMARY KEY,
    order_id        UUID NOT NULL,
    order_number    VARCHAR(20) NOT NULL,
    status          VARCHAR(24) NOT NULL,
    version         BIGINT NOT NULL,
    started_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,
    ready_at        TIMESTAMPTZ,
    CONSTRAINT uq_fulfilments_order UNIQUE (order_id),
    CONSTRAINT ck_fulfilments_status CHECK (status IN (
        'STARTED', 'PICKED', 'PACKED', 'READY_FOR_DISPATCH', 'CANCELLED'
    ))
);

CREATE INDEX idx_fulfilments_status_updated ON fulfilment.fulfilments (status, updated_at DESC);

CREATE TABLE fulfilment.fulfilment_lines (
    id              UUID PRIMARY KEY,
    fulfilment_id   UUID NOT NULL REFERENCES fulfilment.fulfilments (id),
    variant_id      UUID NOT NULL,
    sku             VARCHAR(40) NOT NULL,
    product_name    VARCHAR(120) NOT NULL,
    variant_label   VARCHAR(60) NOT NULL,
    quantity        INTEGER NOT NULL,
    picked          BOOLEAN NOT NULL,
    CONSTRAINT uq_fulfilment_lines_variant UNIQUE (fulfilment_id, variant_id),
    CONSTRAINT ck_fulfilment_lines_quantity CHECK (quantity > 0)
);

CREATE TABLE delivery.deliveries (
    id                  UUID PRIMARY KEY,
    order_id            UUID NOT NULL,
    order_number        VARCHAR(20) NOT NULL,
    fulfilment_id       UUID NOT NULL,
    status              VARCHAR(24) NOT NULL,
    driver_name         VARCHAR(120),
    recipient_name      VARCHAR(120) NOT NULL,
    recipient_phone     VARCHAR(32),
    address_line1       VARCHAR(160) NOT NULL,
    address_line2       VARCHAR(160),
    address_city        VARCHAR(80) NOT NULL,
    address_region      VARCHAR(80) NOT NULL,
    address_postal_code VARCHAR(20) NOT NULL,
    failure_reason      VARCHAR(255),
    version             BIGINT NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL,
    updated_at          TIMESTAMPTZ NOT NULL,
    assigned_at         TIMESTAMPTZ,
    dispatched_at       TIMESTAMPTZ,
    completed_at        TIMESTAMPTZ,
    CONSTRAINT uq_deliveries_order UNIQUE (order_id),
    CONSTRAINT uq_deliveries_fulfilment UNIQUE (fulfilment_id),
    CONSTRAINT ck_deliveries_status CHECK (status IN (
        'PENDING_ASSIGNMENT', 'ASSIGNED', 'OUT_FOR_DELIVERY', 'DELIVERED', 'FAILED'
    ))
);

CREATE INDEX idx_deliveries_status_updated ON delivery.deliveries (status, updated_at DESC);

CREATE TABLE delivery.delivery_attempts (
    id            UUID PRIMARY KEY,
    delivery_id   UUID NOT NULL REFERENCES delivery.deliveries (id),
    outcome       VARCHAR(16) NOT NULL,
    note          VARCHAR(255),
    attempted_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_delivery_attempts_outcome CHECK (outcome IN ('DELIVERED', 'FAILED'))
);

CREATE INDEX idx_delivery_attempts_delivery ON delivery.delivery_attempts (delivery_id, attempted_at);
