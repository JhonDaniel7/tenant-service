CREATE TABLE IF NOT EXISTS tenant_service.tenant_domain
(
    id         UUID PRIMARY KEY,
    tenant_id  UUID         NOT NULL REFERENCES tenant_service.tenant (id) ON DELETE CASCADE,
    -- sempre normalizzato dall'applicazione: minuscolo, senza porta, senza punto finale
    domain     VARCHAR(253) NOT NULL,
    is_primary BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    -- ordine di inserimento affidabile (created_at puo' coincidere per i domini creati insieme)
    seq        BIGINT GENERATED ALWAYS AS IDENTITY,
    CONSTRAINT chk_tenant_domain_lowercase CHECK (domain = lower(domain))
);

-- Un dominio appartiene a un solo tenant
CREATE UNIQUE INDEX IF NOT EXISTS uq_tenant_domain_domain ON tenant_service.tenant_domain (domain);
-- Al massimo un dominio primario per tenant
CREATE UNIQUE INDEX IF NOT EXISTS uq_tenant_domain_primary ON tenant_service.tenant_domain (tenant_id) WHERE is_primary;
CREATE INDEX IF NOT EXISTS idx_tenant_domain_tenant_id ON tenant_service.tenant_domain (tenant_id);
