ALTER TABLE delivery.deliveries
    ADD COLUMN driver_user_id UUID;

CREATE INDEX idx_deliveries_driver_user_updated
    ON delivery.deliveries (driver_user_id, updated_at DESC);
