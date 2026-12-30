INSERT INTO tenant_service.tenant_domain (id, tenant_id, domain, is_primary)
VALUES ('00000000-0000-0000-0000-0000000000d1', '00000000-0000-0000-0000-000000000001', 'localhost', TRUE)
ON CONFLICT (domain) DO NOTHING;
