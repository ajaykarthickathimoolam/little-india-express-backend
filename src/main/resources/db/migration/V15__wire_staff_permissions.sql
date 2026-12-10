-- Expand permission catalog and attach to ADMIN / DELIVERY so JWT authorities are meaningful.

INSERT INTO identity.permissions (id, name) VALUES
    ('cccccccc-cccc-cccc-cccc-ccccccccccc6', 'STAFF_MANAGE'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc7', 'ORDER_MANAGE'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc8', 'FULFILMENT_MANAGE'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc9', 'DELIVERY_MANAGE'),
    ('cccccccc-cccc-cccc-cccc-cccccccccc10', 'DELIVERY_OPERATE'),
    ('cccccccc-cccc-cccc-cccc-cccccccccc11', 'PAYMENT_MANAGE'),
    ('cccccccc-cccc-cccc-cccc-cccccccccc12', 'CATALOGUE_WRITE'),
    ('cccccccc-cccc-cccc-cccc-cccccccccc13', 'NOTIFICATION_READ'),
    ('cccccccc-cccc-cccc-cccc-cccccccccc14', 'AUDIT_READ'),
    ('cccccccc-cccc-cccc-cccc-cccccccccc15', 'REPORT_READ')
ON CONFLICT (id) DO NOTHING;

-- ADMIN: full store operations
INSERT INTO identity.role_permissions (role_id, permission_id) VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc1'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc2'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc3'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc6'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc7'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc8'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc9'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-cccccccccc10'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-cccccccccc11'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-cccccccccc12'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-cccccccccc13'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-cccccccccc14'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-cccccccccc15')
ON CONFLICT DO NOTHING;

-- DELIVERY: field ops only
INSERT INTO identity.role_permissions (role_id, permission_id) VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb3', 'cccccccc-cccc-cccc-cccc-cccccccccc10')
ON CONFLICT DO NOTHING;
