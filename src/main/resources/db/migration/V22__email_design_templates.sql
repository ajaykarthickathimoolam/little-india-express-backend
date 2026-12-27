INSERT INTO notification.notification_templates
    (id, code, event_type, channel, subject_template, body_template, active)
VALUES
    (
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa6',
        'ORDER_CANCELLED',
        'OrderCancelled',
        'EMAIL',
        'Order {{orderNumber}} was cancelled',
        'Hi {{recipientName}}, order {{orderNumber}} has been cancelled. If you did not ask for this or have a question, contact us and we will help.',
        TRUE
    );

UPDATE notification.notification_templates
SET body_template = 'Hi {{recipientName}}, order {{orderNumber}} is confirmed and we are getting your groceries ready.'
WHERE code = 'ORDER_CONFIRMED';
