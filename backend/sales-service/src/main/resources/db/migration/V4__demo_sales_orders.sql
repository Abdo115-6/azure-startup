INSERT INTO sales_orders (
    id, partner_id, idempotency_key, order_date, status, total_amount
) VALUES (
    1, 1, 'demo-order-001', CURRENT_TIMESTAMP, 'PENDING', 899.00
)
ON CONFLICT (idempotency_key) DO NOTHING;

INSERT INTO sales_order_lines (
    order_id, product_id, quantity, unit_price, subtotal
) VALUES (1, 1, 1, 899.00, 899.00)
ON CONFLICT DO NOTHING;

SELECT setval(
    pg_get_serial_sequence('sales_orders', 'id'),
    GREATEST((SELECT COALESCE(MAX(id), 1) FROM sales_orders), 1),
    true
);
