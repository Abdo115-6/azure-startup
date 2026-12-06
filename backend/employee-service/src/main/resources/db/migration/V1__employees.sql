CREATE TABLE employees (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    employee_number VARCHAR(40) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(40),
    job_title VARCHAR(120) NOT NULL,
    department_name VARCHAR(120) NOT NULL,
    hire_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'ON_LEAVE', 'TERMINATED')),
    CONSTRAINT uq_employees_employee_number UNIQUE (employee_number),
    CONSTRAINT uq_employees_email UNIQUE (email)
);

CREATE UNIQUE INDEX idx_employees_employee_number_upper ON employees (upper(employee_number));
CREATE UNIQUE INDEX idx_employees_email_lower ON employees (lower(email));
CREATE INDEX idx_employees_department_last_name ON employees (department_name, last_name);
CREATE INDEX idx_employees_status ON employees (status);