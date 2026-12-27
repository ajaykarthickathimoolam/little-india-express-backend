ALTER TABLE delivery.deliveries
    ADD COLUMN otp_send_count INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN otp_sms_message_id VARCHAR(64),
    ADD COLUMN otp_emailed BOOLEAN NOT NULL DEFAULT FALSE;
