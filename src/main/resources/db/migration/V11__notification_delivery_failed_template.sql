INSERT INTO notification.notification_templates
    (id, code, event_type, channel, subject_template, body_template, active)
VALUES
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa5',
        'DELIVERY_FAILED',
        'DeliveryFailed',
        'EMAIL',
        'Delivery update for order {{orderNumber}}',
        'Hi {{recipientName}}, we could not complete delivery for order {{orderNumber}}. Our store will contact you shortly to rearrange.',
        TRUE
    );
