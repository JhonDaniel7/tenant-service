package com.tenant_service.controllers;

import com.tenant_service.management.tenant.apis.TenantsAPI;
import com.tenant_service.management.tenant.models.CreateTenantRequestDTO;
import com.tenant_service.management.tenant.models.TenantDomainRequestDTO;
import com.tenant_service.management.tenant.models.TenantResponseDTO;
import com.tenant_service.management.tenant.models.UpdateTenantRequestDTO;
import com.tenant_service.services.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Gestione dei tenant: solo PLATFORM_ADMIN (SecurityConfig). */
@RestController
@RequiredArgsConstructor
@Validated
public class TenantController implements TenantsAPI {

    private final TenantService tenantService;

    @Override
    public ResponseEntity<List<TenantResponseDTO>> listTenants() {
        return ResponseEntity.ok(tenantService.findAll());
    }

    @Override
    public ResponseEntity<TenantResponseDTO> createTenant(CreateTenantRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.create(request));
    }

    @Override
    public ResponseEntity<TenantResponseDTO> getTenant(UUID tenantId) {
        return ResponseEntity.ok(tenantService.findById(tenantId));
    }

    @Override
    public ResponseEntity<TenantResponseDTO> updateTenant(UUID tenantId, UpdateTenantRequestDTO request) {
        return ResponseEntity.ok(tenantService.update(tenantId, request));
    }

    @Override
    public ResponseEntity<TenantResponseDTO> addTenantDomain(UUID tenantId, TenantDomainRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.addDomain(tenantId, request));
    }

    @Override
    public ResponseEntity<Void> removeTenantDomain(UUID tenantId, UUID domainId) {
        tenantService.removeDomain(tenantId, domainId);
        return ResponseEntity.noContent().build();
    }
}
