ALTER TABLE delivery.deliveries
    ADD COLUMN cod_otp_hash VARCHAR(128),
    ADD COLUMN cod_otp_expires_at TIMESTAMPTZ,
    ADD COLUMN cod_otp_verified_at TIMESTAMPTZ,
    ADD COLUMN cod_otp_sent_at TIMESTAMPTZ;
