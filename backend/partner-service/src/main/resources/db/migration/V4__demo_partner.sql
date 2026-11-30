INSERT INTO partners (id, name, email, state)
VALUES (16110, 'Demo Partner', 'demo.partner@smarterp.local', 1)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    email = EXCLUDED.email,
    state = EXCLUDED.state;

SELECT setval(
    pg_get_serial_sequence('partners', 'id'),
    GREATEST((SELECT COALESCE(MAX(id), 1) FROM partners), 1),
    true
);
