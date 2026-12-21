CREATE TABLE accounting_entries (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    type VARCHAR(20) NOT NULL,
    description VARCHAR(240) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL,
    partner_id BIGINT,
    entry_date DATE NOT NULL
);

CREATE INDEX idx_accounting_entries_type_date ON accounting_entries (type, entry_date DESC);