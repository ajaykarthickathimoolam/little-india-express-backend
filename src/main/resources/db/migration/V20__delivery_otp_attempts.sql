ALTER TABLE delivery.deliveries
    ADD COLUMN cod_otp_failed_attempts INTEGER NOT NULL DEFAULT 0;
