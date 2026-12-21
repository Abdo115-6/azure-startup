CREATE TABLE purchase_orders (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    supplier_partner_id BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL,
    expected_delivery_date DATE,
    total_amount NUMERIC(19, 2) NOT NULL CHECK (total_amount >= 0),
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'ORDERED', 'RECEIVED', 'CANCELLED'))
);

CREATE INDEX idx_purchase_orders_supplier_created ON purchase_orders (supplier_partner_id, created_at DESC);
CREATE INDEX idx_purchase_orders_status ON purchase_orders (status);

CREATE TABLE purchase_order_lines (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    purchase_order_id BIGINT NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    product_sku VARCHAR(100) NOT NULL,
    description VARCHAR(200) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(19, 2) NOT NULL CHECK (unit_price > 0),
    line_total NUMERIC(19, 2) NOT NULL CHECK (line_total > 0)
);

CREATE INDEX idx_purchase_order_lines_order ON purchase_order_lines (purchase_order_id);