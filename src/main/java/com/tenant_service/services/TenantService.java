package com.tenant_service.services;

import com.tenant_service.management.tenant.models.CreateTenantRequestDTO;
import com.tenant_service.management.tenant.models.ResolvedTenantDTO;
import com.tenant_service.management.tenant.models.TenantDomainRequestDTO;
import com.tenant_service.management.tenant.models.TenantResponseDTO;
import com.tenant_service.management.tenant.models.UpdateTenantRequestDTO;

import java.util.List;
import java.util.UUID;

public interface TenantService {

    List<TenantResponseDTO> findAll();

    TenantResponseDTO findById(UUID tenantId);

    TenantResponseDTO create(CreateTenantRequestDTO request);

    TenantResponseDTO update(UUID tenantId, UpdateTenantRequestDTO request);

    TenantResponseDTO addDomain(UUID tenantId, TenantDomainRequestDTO request);

    void removeDomain(UUID tenantId, UUID domainId);

    ResolvedTenantDTO resolve(String host);
}
