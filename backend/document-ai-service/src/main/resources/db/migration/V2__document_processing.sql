CREATE TABLE documents (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    storage_reference VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    extracted_text TEXT,
    CONSTRAINT chk_documents_status CHECK (status IN ('RECEIVED', 'PROCESSING', 'PROCESSED', 'FAILED'))
);

CREATE INDEX idx_documents_created_at ON documents (created_at DESC);
CREATE INDEX idx_documents_status ON documents (status);