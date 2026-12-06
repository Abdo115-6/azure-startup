CREATE TABLE job_openings (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    title VARCHAR(160) NOT NULL,
    department_name VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    location VARCHAR(160),
    employment_type VARCHAR(20) NOT NULL CHECK (employment_type IN ('FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'CLOSED'))
);

CREATE INDEX idx_job_openings_status_created ON job_openings (status, created_at DESC);

CREATE TABLE job_applications (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    job_opening_id BIGINT NOT NULL REFERENCES job_openings(id) ON DELETE CASCADE,
    candidate_name VARCHAR(160) NOT NULL,
    candidate_email VARCHAR(255) NOT NULL,
    resume_reference VARCHAR(1000),
    status VARCHAR(20) NOT NULL CHECK (status IN ('APPLIED', 'SCREENING', 'INTERVIEW', 'OFFERED', 'HIRED', 'REJECTED', 'WITHDRAWN'))
);

CREATE UNIQUE INDEX idx_job_applications_job_email ON job_applications (job_opening_id, lower(candidate_email));
CREATE INDEX idx_job_applications_status_created ON job_applications (status, created_at DESC);