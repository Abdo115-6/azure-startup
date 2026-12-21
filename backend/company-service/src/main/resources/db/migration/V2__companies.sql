CREATE TABLE companies (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    name VARCHAR(160) NOT NULL,
    tax_identifier VARCHAR(80) NOT NULL,
    industry VARCHAR(120),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_companies_tax_identifier UNIQUE (tax_identifier)
);

CREATE UNIQUE INDEX idx_companies_tax_identifier_lower ON companies (lower(tax_identifier));