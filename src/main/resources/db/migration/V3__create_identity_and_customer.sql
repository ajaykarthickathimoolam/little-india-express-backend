CREATE TABLE identity.users (
    id             UUID PRIMARY KEY,
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,
    status         VARCHAR(32) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE identity.roles (
    id    UUID PRIMARY KEY,
    name  VARCHAR(64) NOT NULL,
    CONSTRAINT uq_roles_name UNIQUE (name)
);

CREATE TABLE identity.permissions (
    id    UUID PRIMARY KEY,
    name  VARCHAR(64) NOT NULL,
    CONSTRAINT uq_permissions_name UNIQUE (name)
);

CREATE TABLE identity.role_permissions (
    role_id        UUID NOT NULL REFERENCES identity.roles (id),
    permission_id  UUID NOT NULL REFERENCES identity.permissions (id),
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE identity.user_roles (
    user_id  UUID NOT NULL REFERENCES identity.users (id),
    role_id  UUID NOT NULL REFERENCES identity.roles (id),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE identity.refresh_tokens (
    id           UUID PRIMARY KEY,
    user_id      UUID NOT NULL REFERENCES identity.users (id),
    token_hash   VARCHAR(64) NOT NULL,
    expires_at   TIMESTAMPTZ NOT NULL,
    revoked_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_user ON identity.refresh_tokens (user_id);

CREATE TABLE customer.customers (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL,
    full_name   VARCHAR(120) NOT NULL,
    email       VARCHAR(255) NOT NULL,
    phone       VARCHAR(32),
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_customers_user UNIQUE (user_id),
    CONSTRAINT uq_customers_email UNIQUE (email)
);

CREATE TABLE customer.customer_addresses (
    id           UUID PRIMARY KEY,
    customer_id  UUID NOT NULL REFERENCES customer.customers (id),
    line1        VARCHAR(160) NOT NULL,
    line2        VARCHAR(160),
    city         VARCHAR(80) NOT NULL,
    region       VARCHAR(80) NOT NULL,
    postal_code  VARCHAR(20) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_customer_addresses_customer ON customer.customer_addresses (customer_id);

INSERT INTO identity.roles (id, name) VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1', 'CUSTOMER'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'ADMIN');

INSERT INTO identity.permissions (id, name) VALUES
    ('cccccccc-cccc-cccc-cccc-ccccccccccc1', 'PROFILE_READ'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc2', 'PROFILE_WRITE'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc3', 'ADDRESS_WRITE'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc4', 'CUSTOMER_READ'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc5', 'INVENTORY_WRITE');

INSERT INTO identity.role_permissions (role_id, permission_id) VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1', 'cccccccc-cccc-cccc-cccc-ccccccccccc1'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1', 'cccccccc-cccc-cccc-cccc-ccccccccccc2'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1', 'cccccccc-cccc-cccc-cccc-ccccccccccc3'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc4'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2', 'cccccccc-cccc-cccc-cccc-ccccccccccc5');

-- Local development only. Sign in as admin@littleindiaexpress.local with password LocalAdmin1.
INSERT INTO identity.users (id, email, password_hash, status, created_at) VALUES (
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    'admin@littleindiaexpress.local',
    '$2y$05$gLgYKXImNdFxGRsHfZLHcOtM9csx6orUXGLqrZaB3nvZAxy3enSTi',
    'ACTIVE',
    TIMESTAMPTZ '2026-12-09T00:00:00Z'
);

INSERT INTO identity.user_roles (user_id, role_id) VALUES (
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb2'
);
