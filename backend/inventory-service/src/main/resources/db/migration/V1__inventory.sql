CREATE TABLE stock_items (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    sku VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    quantity_on_hand INTEGER NOT NULL DEFAULT 0 CHECK (quantity_on_hand >= 0),
    reorder_level INTEGER NOT NULL CHECK (reorder_level >= 0)
);

CREATE UNIQUE INDEX idx_stock_items_sku_lower ON stock_items (lower(sku));

CREATE TABLE stock_movements (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(255),
    updated_at TIMESTAMPTZ,
    updated_by VARCHAR(255),
    stock_item_id BIGINT NOT NULL REFERENCES stock_items(id),
    type VARCHAR(20) NOT NULL CHECK (type IN ('RECEIPT', 'ISSUE')),
    quantity_change INTEGER NOT NULL CHECK (quantity_change <> 0),
    reference VARCHAR(160)
);

CREATE INDEX idx_stock_movements_item_created ON stock_movements (stock_item_id, created_at DESC);