CREATE TABLE pricing.offer_campaigns (
    id          UUID PRIMARY KEY,
    title       VARCHAR(120) NOT NULL,
    subtitle    VARCHAR(240),
    starts_at   TIMESTAMPTZ NOT NULL,
    ends_at     TIMESTAMPTZ NOT NULL,
    enabled     BOOLEAN NOT NULL DEFAULT TRUE,
    banner_id   UUID NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_offer_campaigns_period CHECK (ends_at > starts_at)
);

CREATE INDEX idx_offer_campaigns_window ON pricing.offer_campaigns (starts_at, ends_at) WHERE enabled;

CREATE TABLE pricing.offer_banners (
    id            UUID PRIMARY KEY,
    campaign_id   UUID NOT NULL REFERENCES pricing.offer_campaigns (id) ON DELETE CASCADE,
    content_type  VARCHAR(32) NOT NULL,
    image         BYTEA NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_offer_banners_campaign UNIQUE (campaign_id),
    CONSTRAINT ck_offer_banners_type CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp'))
);

CREATE TABLE pricing.offer_items (
    id                UUID PRIMARY KEY,
    campaign_id       UUID NOT NULL REFERENCES pricing.offer_campaigns (id) ON DELETE CASCADE,
    product_id        UUID NOT NULL,
    title             VARCHAR(120) NOT NULL,
    discount_percent  INTEGER NOT NULL,
    display_order     INTEGER NOT NULL,
    CONSTRAINT uq_offer_items_product UNIQUE (campaign_id, product_id),
    CONSTRAINT ck_offer_items_discount CHECK (discount_percent BETWEEN 1 AND 90)
);

CREATE INDEX idx_offer_items_product ON pricing.offer_items (product_id);
