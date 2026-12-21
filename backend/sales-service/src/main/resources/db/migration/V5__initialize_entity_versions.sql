UPDATE sales_orders SET version = 0 WHERE version IS NULL;
UPDATE sales_order_lines SET version = 0 WHERE version IS NULL;
UPDATE products SET version = 0 WHERE version IS NULL;
