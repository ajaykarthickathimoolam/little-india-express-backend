CREATE TABLE catalogue.combo_items (
    id                  UUID PRIMARY KEY,
    combo_product_id    UUID NOT NULL REFERENCES catalogue.products (id),
    component_variant_id UUID NOT NULL REFERENCES catalogue.product_variants (id),
    quantity            INTEGER NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_combo_items_component UNIQUE (combo_product_id, component_variant_id),
    CONSTRAINT ck_combo_items_quantity CHECK (quantity > 0)
);

CREATE INDEX idx_combo_items_product ON catalogue.combo_items (combo_product_id);
