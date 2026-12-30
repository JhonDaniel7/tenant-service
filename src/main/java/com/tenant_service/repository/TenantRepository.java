package com.tenant_service.repository;

import com.tenant_service.entities.Tenant;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    boolean existsBySlug(String slug);

    /** Con i domini in un'unica query (niente N+1 nella lista). */
    @EntityGraph(attributePaths = "domains")
    List<Tenant> findAllByOrderByCreatedAtAsc();
}
