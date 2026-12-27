ALTER TABLE notification.notification_templates
    DROP CONSTRAINT ck_notification_templates_channel;

ALTER TABLE notification.notification_templates
    DROP CONSTRAINT uq_notification_templates_event;

ALTER TABLE notification.notification_templates
    ADD CONSTRAINT ck_notification_templates_channel CHECK (channel IN ('EMAIL', 'SMS'));

ALTER TABLE notification.notification_templates
    ADD CONSTRAINT uq_notification_templates_event_channel UNIQUE (event_type, channel);

ALTER TABLE notification.notifications
    DROP CONSTRAINT ck_notifications_channel;

ALTER TABLE notification.notifications
    DROP CONSTRAINT uq_notifications_source_event;

ALTER TABLE notification.notifications
    ADD CONSTRAINT ck_notifications_channel CHECK (channel IN ('EMAIL', 'SMS'));

ALTER TABLE notification.notifications
    ADD CONSTRAINT uq_notifications_source_event_channel UNIQUE (source_event_id, channel);

INSERT INTO notification.notification_templates
    (id, code, event_type, channel, subject_template, body_template, active)
VALUES
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaab1',
        'ORDER_PLACED_SMS',
        'OrderPlaced',
        'SMS',
        'Order {{orderNumber}} received',
        'Little India Express: we received order {{orderNumber}} for {{totalFormatted}}.',
        TRUE
    ),
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaab2',
        'ORDER_CONFIRMED_SMS',
        'OrderConfirmed',
        'SMS',
        'Order {{orderNumber}} confirmed',
        'Little India Express: order {{orderNumber}} is confirmed.',
        TRUE
    ),
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaab3',
        'OUT_FOR_DELIVERY_SMS',
        'DeliveryDispatched',
        'SMS',
        'Order {{orderNumber}} out for delivery',
        'Little India Express: order {{orderNumber}} is out for delivery{{driverClause}}.',
        TRUE
    ),
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaab4',
        'DELIVERED_SMS',
        'DeliveryCompleted',
        'SMS',
        'Order {{orderNumber}} delivered',
        'Little India Express: order {{orderNumber}} was delivered.',
        TRUE
    ),
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaab5',
        'DELIVERY_FAILED_SMS',
        'DeliveryFailed',
        'SMS',
        'Delivery update for {{orderNumber}}',
        'Little India Express: we could not complete delivery for order {{orderNumber}}. The store will contact you.',
        TRUE
    );
