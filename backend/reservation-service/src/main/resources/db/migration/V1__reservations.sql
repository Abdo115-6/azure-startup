CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE reservations (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    resource_code VARCHAR(100) NOT NULL,
    partner_id BIGINT NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    notes VARCHAR(1000),
    status VARCHAR(20) NOT NULL,
    CONSTRAINT chk_reservations_interval CHECK (ends_at > starts_at),
    CONSTRAINT chk_reservations_status CHECK (status IN ('RESERVED', 'CANCELLED')),
    CONSTRAINT ex_reservations_resource_time EXCLUDE USING gist (
        lower(resource_code) WITH =,
        tstzrange(starts_at, ends_at, '[)') WITH &&
    ) WHERE (status = 'RESERVED')
);

CREATE INDEX idx_reservations_resource_time ON reservations (lower(resource_code), starts_at, ends_at)
    WHERE status = 'RESERVED';
CREATE INDEX idx_reservations_partner_start ON reservations (partner_id, starts_at);