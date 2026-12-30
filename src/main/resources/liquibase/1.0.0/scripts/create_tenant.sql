CREATE TABLE IF NOT EXISTS tenant_service.tenant
(
    id         UUID PRIMARY KEY,
    slug       VARCHAR(50)  NOT NULL,
    name       VARCHAR(150) NOT NULL,
    status     VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_tenant_status CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    CONSTRAINT chk_tenant_slug CHECK (slug ~ '^[a-z0-9]([a-z0-9-]*[a-z0-9])?$')
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_tenant_slug ON tenant_service.tenant (slug);
