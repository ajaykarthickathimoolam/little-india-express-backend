CREATE TABLE notification.notification_templates (
    id                UUID PRIMARY KEY,
    code              VARCHAR(64) NOT NULL,
    event_type        VARCHAR(64) NOT NULL,
    channel           VARCHAR(16) NOT NULL,
    subject_template  VARCHAR(255) NOT NULL,
    body_template     TEXT NOT NULL,
    active            BOOLEAN NOT NULL,
    CONSTRAINT uq_notification_templates_code UNIQUE (code),
    CONSTRAINT uq_notification_templates_event UNIQUE (event_type),
    CONSTRAINT ck_notification_templates_channel CHECK (channel IN ('EMAIL'))
);

CREATE TABLE notification.notifications (
    id                UUID PRIMARY KEY,
    source_event_id   UUID NOT NULL,
    event_type        VARCHAR(64) NOT NULL,
    template_code     VARCHAR(64) NOT NULL,
    channel           VARCHAR(16) NOT NULL,
    recipient         VARCHAR(255) NOT NULL,
    subject           VARCHAR(255) NOT NULL,
    body              TEXT NOT NULL,
    status            VARCHAR(16) NOT NULL,
    order_id          UUID,
    order_number      VARCHAR(20),
    created_at        TIMESTAMPTZ NOT NULL,
    updated_at        TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_notifications_source_event UNIQUE (source_event_id),
    CONSTRAINT ck_notifications_channel CHECK (channel IN ('EMAIL')),
    CONSTRAINT ck_notifications_status CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);

CREATE INDEX idx_notifications_created ON notification.notifications (created_at DESC);
CREATE INDEX idx_notifications_status_created ON notification.notifications (status, created_at DESC);

CREATE TABLE notification.notification_attempts (
    id                UUID PRIMARY KEY,
    notification_id   UUID NOT NULL REFERENCES notification.notifications (id),
    outcome           VARCHAR(16) NOT NULL,
    detail            VARCHAR(512),
    attempted_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_notification_attempts_outcome CHECK (outcome IN ('SENT', 'FAILED'))
);

CREATE INDEX idx_notification_attempts_notification
    ON notification.notification_attempts (notification_id, attempted_at);

INSERT INTO notification.notification_templates
    (id, code, event_type, channel, subject_template, body_template, active)
VALUES
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1',
        'ORDER_PLACED',
        'OrderPlaced',
        'EMAIL',
        'We received order {{orderNumber}}',
        'Hi {{recipientName}}, thanks for shopping with Little India Express. Order {{orderNumber}} is placed for {{totalFormatted}}. We will confirm it shortly.',
        TRUE
    ),
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2',
        'ORDER_CONFIRMED',
        'OrderConfirmed',
        'EMAIL',
        'Order {{orderNumber}} is confirmed',
        'Hi {{recipientName}}, order {{orderNumber}} is confirmed and our kitchen team will start preparing it.',
        TRUE
    ),
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa3',
        'OUT_FOR_DELIVERY',
        'DeliveryDispatched',
        'EMAIL',
        'Order {{orderNumber}} is out for delivery',
        'Hi {{recipientName}}, order {{orderNumber}} is out for delivery{{driverClause}}. Track it anytime in your account.',
        TRUE
    ),
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa4',
        'DELIVERED',
        'DeliveryCompleted',
        'EMAIL',
        'Order {{orderNumber}} was delivered',
        'Hi {{recipientName}}, order {{orderNumber}} was delivered. Enjoy your groceries from Little India Express.',
        TRUE
    );
