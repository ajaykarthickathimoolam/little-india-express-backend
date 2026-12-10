ALTER TABLE inventory.stock_reservations
    ADD COLUMN status_changed_at TIMESTAMPTZ,
    ADD CONSTRAINT ck_stock_reservations_status
        CHECK (status IN ('ACTIVE', 'COMMITTED', 'RELEASED', 'EXPIRED'));

CREATE INDEX idx_stock_reservations_active_expiry
    ON inventory.stock_reservations (expires_at)
    WHERE status = 'ACTIVE';

CREATE TABLE cart.carts (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL,
    version     BIGINT NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_carts_user UNIQUE (user_id)
);

CREATE TABLE cart.cart_items (
    id          UUID PRIMARY KEY,
    cart_id     UUID NOT NULL REFERENCES cart.carts (id),
    variant_id  UUID NOT NULL,
    quantity    INTEGER NOT NULL,
    added_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_cart_items_variant UNIQUE (cart_id, variant_id),
    CONSTRAINT ck_cart_items_quantity CHECK (quantity BETWEEN 1 AND 50)
);

CREATE SEQUENCE ordering.order_number_seq START WITH 100001;

CREATE TABLE ordering.orders (
    id                    UUID PRIMARY KEY,
    order_number          VARCHAR(20) NOT NULL,
    customer_id           UUID NOT NULL,
    user_id               UUID NOT NULL,
    status                VARCHAR(16) NOT NULL,
    subtotal_minor        BIGINT NOT NULL,
    total_minor           BIGINT NOT NULL,
    currency              VARCHAR(3) NOT NULL,
    recipient_name        VARCHAR(120) NOT NULL,
    recipient_phone       VARCHAR(32),
    address_line1         VARCHAR(160) NOT NULL,
    address_line2         VARCHAR(160),
    address_city          VARCHAR(80) NOT NULL,
    address_region        VARCHAR(80) NOT NULL,
    address_postal_code   VARCHAR(20) NOT NULL,
    idempotency_key       VARCHAR(128) NOT NULL,
    version               BIGINT NOT NULL,
    placed_at             TIMESTAMPTZ NOT NULL,
    updated_at            TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_orders_number UNIQUE (order_number),
    CONSTRAINT uq_orders_idempotency UNIQUE (user_id, idempotency_key),
    CONSTRAINT ck_orders_status CHECK (status IN ('PLACED', 'CONFIRMED', 'CANCELLED')),
    CONSTRAINT ck_orders_totals CHECK (subtotal_minor > 0 AND total_minor >= subtotal_minor)
);

CREATE INDEX idx_orders_user_placed ON ordering.orders (user_id, placed_at DESC);
CREATE INDEX idx_orders_status_placed ON ordering.orders (status, placed_at DESC);

CREATE TABLE ordering.order_lines (
    id                UUID PRIMARY KEY,
    order_id          UUID NOT NULL REFERENCES ordering.orders (id),
    line_number       INTEGER NOT NULL,
    variant_id        UUID NOT NULL,
    sku               VARCHAR(40) NOT NULL,
    product_name      VARCHAR(120) NOT NULL,
    variant_label     VARCHAR(60) NOT NULL,
    unit_price_minor  BIGINT NOT NULL,
    quantity          INTEGER NOT NULL,
    line_total_minor  BIGINT NOT NULL,
    reservation_id    UUID NOT NULL,
    CONSTRAINT uq_order_lines_number UNIQUE (order_id, line_number),
    CONSTRAINT ck_order_lines_quantity CHECK (quantity > 0),
    CONSTRAINT ck_order_lines_total CHECK (line_total_minor = unit_price_minor * quantity)
);

CREATE TABLE ordering.order_status_history (
    id           UUID PRIMARY KEY,
    order_id     UUID NOT NULL REFERENCES ordering.orders (id),
    from_status  VARCHAR(16),
    to_status    VARCHAR(16) NOT NULL,
    reason       VARCHAR(255),
    changed_by   UUID NOT NULL,
    changed_at   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_order_status_history_order ON ordering.order_status_history (order_id, changed_at);
