CREATE TABLE inventory.stock_items (
    id                      UUID PRIMARY KEY,
    variant_id              UUID NOT NULL,
    on_hand_quantity        INTEGER NOT NULL,
    reserved_quantity       INTEGER NOT NULL,
    safety_stock_quantity   INTEGER NOT NULL,
    version                 BIGINT NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL,
    updated_at              TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_stock_items_variant UNIQUE (variant_id),
    CONSTRAINT ck_stock_items_on_hand_non_negative CHECK (on_hand_quantity >= 0),
    CONSTRAINT ck_stock_items_reserved_non_negative CHECK (reserved_quantity >= 0),
    CONSTRAINT ck_stock_items_safety_non_negative CHECK (safety_stock_quantity >= 0),
    CONSTRAINT ck_stock_items_available_non_negative
        CHECK ((on_hand_quantity - reserved_quantity - safety_stock_quantity) >= 0)
);

CREATE TABLE inventory.stock_reservations (
    id               UUID PRIMARY KEY,
    stock_item_id    UUID NOT NULL REFERENCES inventory.stock_items (id),
    variant_id       UUID NOT NULL,
    quantity         INTEGER NOT NULL,
    status           VARCHAR(32) NOT NULL,
    idempotency_key  VARCHAR(128) NOT NULL,
    reserved_at      TIMESTAMPTZ NOT NULL,
    expires_at       TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_stock_reservations_idempotency UNIQUE (idempotency_key),
    CONSTRAINT ck_stock_reservations_quantity_positive CHECK (quantity > 0)
);

CREATE INDEX idx_stock_reservations_variant ON inventory.stock_reservations (variant_id);

CREATE TABLE inventory.stock_movements (
    id              UUID PRIMARY KEY,
    stock_item_id   UUID NOT NULL REFERENCES inventory.stock_items (id),
    variant_id      UUID NOT NULL,
    movement_type   VARCHAR(32) NOT NULL,
    quantity        INTEGER NOT NULL,
    reservation_id  UUID,
    reason          VARCHAR(255),
    occurred_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_stock_movements_quantity_positive CHECK (quantity > 0)
);

CREATE INDEX idx_stock_movements_variant ON inventory.stock_movements (variant_id);
