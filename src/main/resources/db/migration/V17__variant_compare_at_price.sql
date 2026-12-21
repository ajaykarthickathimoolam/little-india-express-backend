ALTER TABLE pricing.variant_prices
    ADD COLUMN compare_at_minor BIGINT;

ALTER TABLE pricing.variant_prices
    ADD CONSTRAINT ck_variant_prices_compare_at
    CHECK (compare_at_minor IS NULL OR compare_at_minor > amount_minor);
