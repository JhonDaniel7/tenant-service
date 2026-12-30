package com.tenant_service.repository;

import com.tenant_service.entities.TenantDomain;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TenantDomainRepository extends JpaRepository<TenantDomain, UUID> {

    boolean existsByDomain(String domain);

    /** {@code domain} gia' normalizzato. */
    @EntityGraph(attributePaths = "tenant")
    Optional<TenantDomain> findByDomain(String domain);
}
