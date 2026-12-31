CREATE TABLE catalogue.product_images (
    id            UUID PRIMARY KEY,
    product_id    UUID NOT NULL REFERENCES catalogue.products (id) ON DELETE CASCADE,
    content_type  VARCHAR(32) NOT NULL,
    image         BYTEA NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_product_images_product UNIQUE (product_id),
    CONSTRAINT ck_product_images_type CHECK (content_type IN ('image/jpeg', 'image/png', 'image/webp'))
);
