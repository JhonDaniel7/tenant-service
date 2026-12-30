package com.tenant_service.controllers;

import com.tenant_service.management.tenant.apis.InternalAPI;
import com.tenant_service.management.tenant.models.ResolvedTenantDTO;
import com.tenant_service.services.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

/** Risoluzione host -> tenant per gli altri microservizi: solo con X-Internal-Api-Key (SecurityConfig). */
@RestController
@RequiredArgsConstructor
@Validated
public class InternalTenantController implements InternalAPI {

    private final TenantService tenantService;

    @Override
    public ResponseEntity<ResolvedTenantDTO> resolveTenant(String host) {
        return ResponseEntity.ok(tenantService.resolve(host));
    }
}
