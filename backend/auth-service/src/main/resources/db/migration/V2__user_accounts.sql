CREATE TABLE user_accounts (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    email VARCHAR(255) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_user_accounts_email UNIQUE (email),
    CONSTRAINT chk_user_accounts_role CHECK (role IN ('USER', 'ADMIN'))
);

CREATE UNIQUE INDEX idx_user_accounts_email_lower ON user_accounts (lower(email));