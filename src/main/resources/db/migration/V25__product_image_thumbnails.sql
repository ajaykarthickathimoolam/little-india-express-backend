ALTER TABLE catalogue.product_images
    ADD COLUMN thumbnail BYTEA,
    ADD COLUMN thumbnail_content_type VARCHAR(32);

ALTER TABLE catalogue.product_images
    ADD CONSTRAINT ck_product_images_thumbnail_type
        CHECK (thumbnail_content_type IS NULL OR thumbnail_content_type IN ('image/jpeg', 'image/png', 'image/webp'));
