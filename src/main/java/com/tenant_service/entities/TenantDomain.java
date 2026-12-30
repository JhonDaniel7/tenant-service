package com.tenant_service.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/** Un dominio (host) che porta a un tenant. Sempre salvato normalizzato, vedi DomainNormalizer. */
@Entity
@Table(name = "tenant_domain")
@Getter
@Setter
@NoArgsConstructor
public class TenantDomain {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false, updatable = false)
    private Tenant tenant;

    @Column(nullable = false, length = 253)
    private String domain;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** Ordine di inserimento, assegnato dal DB (identity): solo per ordinare. */
    @Column(name = "seq", insertable = false, updatable = false)
    private Long seq;

    public TenantDomain(String domain, boolean primary) {
        this.domain = domain;
        this.primary = primary;
    }

    @PrePersist
    void onPrePersist() {
        createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
