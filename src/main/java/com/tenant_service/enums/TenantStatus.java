package com.tenant_service.enums;

public enum TenantStatus {
    /** Negozio operativo. */
    ACTIVE,
    /** Negozio sospeso (es. abbonamento scaduto): i dati restano, ma gli altri servizi lo bloccano. */
    SUSPENDED
}
