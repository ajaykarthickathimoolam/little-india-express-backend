CREATE TABLE catalogue.categories (
    id          UUID PRIMARY KEY,
    name        VARCHAR(80) NOT NULL,
    slug        VARCHAR(96) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_categories_slug UNIQUE (slug)
);

CREATE TABLE catalogue.products (
    id           UUID PRIMARY KEY,
    category_id  UUID NOT NULL REFERENCES catalogue.categories (id),
    name         VARCHAR(120) NOT NULL,
    slug         VARCHAR(140) NOT NULL,
    description  VARCHAR(1000),
    image_url    VARCHAR(500),
    status       VARCHAR(16) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    updated_at   TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_products_slug UNIQUE (slug),
    CONSTRAINT ck_products_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE INDEX idx_products_category_status ON catalogue.products (category_id, status);

CREATE TABLE catalogue.product_variants (
    id          UUID PRIMARY KEY,
    product_id  UUID NOT NULL REFERENCES catalogue.products (id),
    sku         VARCHAR(40) NOT NULL,
    label       VARCHAR(60) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_product_variants_sku UNIQUE (sku)
);

CREATE INDEX idx_product_variants_product ON catalogue.product_variants (product_id);

CREATE TABLE pricing.price_lists (
    id        UUID PRIMARY KEY,
    code      VARCHAR(32) NOT NULL,
    currency  VARCHAR(3) NOT NULL,
    CONSTRAINT uq_price_lists_code UNIQUE (code)
);

CREATE TABLE pricing.variant_prices (
    id              UUID PRIMARY KEY,
    price_list_id   UUID NOT NULL REFERENCES pricing.price_lists (id),
    variant_id      UUID NOT NULL,
    amount_minor    BIGINT NOT NULL,
    currency        VARCHAR(3) NOT NULL,
    effective_from  TIMESTAMPTZ NOT NULL,
    effective_to    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_variant_prices_positive CHECK (amount_minor > 0),
    CONSTRAINT ck_variant_prices_period CHECK (effective_to IS NULL OR effective_to >= effective_from)
);

CREATE UNIQUE INDEX uq_variant_prices_open
    ON pricing.variant_prices (price_list_id, variant_id)
    WHERE effective_to IS NULL;

CREATE INDEX idx_variant_prices_variant ON pricing.variant_prices (variant_id, effective_from);

INSERT INTO pricing.price_lists (id, code, currency) VALUES
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'DEFAULT', 'USD');
