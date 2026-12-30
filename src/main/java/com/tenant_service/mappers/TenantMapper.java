package com.tenant_service.mappers;

import com.tenant_service.entities.Tenant;
import com.tenant_service.entities.TenantDomain;
import com.tenant_service.management.tenant.models.ResolvedTenantDTO;
import com.tenant_service.management.tenant.models.TenantDomainResponseDTO;
import com.tenant_service.management.tenant.models.TenantResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper
public interface TenantMapper {

    TenantResponseDTO toResponse(Tenant tenant);

    List<TenantResponseDTO> toResponses(List<Tenant> tenants);

    TenantDomainResponseDTO toDomainResponse(TenantDomain domain);

    @Mapping(target = "tenantId", source = "id")
    ResolvedTenantDTO toResolved(Tenant tenant);
}
