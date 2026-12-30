INSERT INTO tenant_service.tenant (id, slug, name, status)
VALUES ('00000000-0000-0000-0000-000000000001', 'bea-jaimes', 'Bea Jaimes', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;
