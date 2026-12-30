package com.tenant_service.services;

import com.tenant_service.entities.Tenant;
import com.tenant_service.entities.TenantDomain;
import com.tenant_service.enums.TenantStatus;
import com.tenant_service.exceptions.InvalidTenantDataException;
import com.tenant_service.exceptions.TenantConflictException;
import com.tenant_service.exceptions.TenantNotFoundException;
import com.tenant_service.management.tenant.models.CreateTenantRequestDTO;
import com.tenant_service.management.tenant.models.ResolvedTenantDTO;
import com.tenant_service.management.tenant.models.TenantDomainRequestDTO;
import com.tenant_service.management.tenant.models.TenantResponseDTO;
import com.tenant_service.management.tenant.models.UpdateTenantRequestDTO;
import com.tenant_service.mappers.TenantMapper;
import com.tenant_service.repository.TenantDomainRepository;
import com.tenant_service.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final TenantDomainRepository domainRepository;
    private final TenantMapper tenantMapper;

    @Override
    @Transactional(readOnly = true)
    public List<TenantResponseDTO> findAll() {
        return tenantMapper.toResponses(tenantRepository.findAllByOrderByCreatedAtAsc());
    }

    @Override
    @Transactional(readOnly = true)
    public TenantResponseDTO findById(UUID tenantId) {
        return tenantMapper.toResponse(getTenant(tenantId));
    }

    @Override
    @Transactional
    public TenantResponseDTO create(CreateTenantRequestDTO request) {
        String slug = DomainNormalizer.normalizeSlug(request.getSlug());
        if (tenantRepository.existsBySlug(slug)) {
            throw new TenantConflictException("SLUG_ALREADY_EXISTS", "Slug gia' in uso: '" + slug + "'");
        }

        Tenant tenant = new Tenant();
        tenant.setSlug(slug);
        tenant.setName(requireName(request.getName()));
        tenant.setStatus(TenantStatus.ACTIVE);

        List<TenantDomainRequestDTO> requested = request.getDomains() == null ? List.of() : request.getDomains();
        long primaries = requested.stream().filter(d -> Boolean.TRUE.equals(d.getPrimary())).count();
        if (primaries > 1) {
            throw new InvalidTenantDataException("INVALID_DOMAIN", "Al massimo un dominio puo' essere primario");
        }
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < requested.size(); i++) {
            TenantDomainRequestDTO d = requested.get(i);
            String domain = DomainNormalizer.normalizeDomain(d.getDomain());
            if (!seen.add(domain)) {
                throw new InvalidTenantDataException("INVALID_DOMAIN", "Dominio ripetuto nella richiesta: '" + domain + "'");
            }
            ensureDomainFree(domain);
            // Nessun primario indicato: il primo della lista
            boolean primary = primaries == 0 ? i == 0 : Boolean.TRUE.equals(d.getPrimary());
            tenant.addDomain(new TenantDomain(domain, primary));
        }

        Tenant saved = tenantRepository.saveAndFlush(tenant);
        log.info("Tenant creato: id={}, slug={}, domini={}", saved.getId(), saved.getSlug(), seen);
        return tenantMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public TenantResponseDTO update(UUID tenantId, UpdateTenantRequestDTO request) {
        Tenant tenant = getTenant(tenantId);
        if (request.getName() != null) {
            tenant.setName(requireName(request.getName()));
        }
        if (request.getStatus() != null) {
            TenantStatus newStatus = TenantStatus.valueOf(request.getStatus().name());
            if (newStatus != tenant.getStatus()) {
                log.info("Tenant {} ({}): stato {} -> {}", tenant.getId(), tenant.getSlug(), tenant.getStatus(), newStatus);
                tenant.setStatus(newStatus);
            }
        }
        return tenantMapper.toResponse(tenantRepository.saveAndFlush(tenant));
    }

    @Override
    @Transactional
    public TenantResponseDTO addDomain(UUID tenantId, TenantDomainRequestDTO request) {
        Tenant tenant = getTenant(tenantId);
        String domain = DomainNormalizer.normalizeDomain(request.getDomain());
        ensureDomainFree(domain);

        boolean primary = Boolean.TRUE.equals(request.getPrimary()) || tenant.getDomains().isEmpty();
        if (primary) {
            // Prima tolgo il vecchio primario e lo scrivo: Hibernate esegue gli INSERT prima degli UPDATE,
            // e l'indice "un solo primario per tenant" vedrebbe due primari insieme
            tenant.primaryDomain().ifPresent(old -> old.setPrimary(false));
            tenantRepository.flush();
        }
        tenant.addDomain(new TenantDomain(domain, primary));

        Tenant saved = tenantRepository.saveAndFlush(tenant);
        log.info("Tenant {} ({}): aggiunto dominio {} (primario={})", saved.getId(), saved.getSlug(), domain, primary);
        return tenantMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void removeDomain(UUID tenantId, UUID domainId) {
        Tenant tenant = getTenant(tenantId);
        TenantDomain domain = tenant.getDomains().stream()
                .filter(d -> d.getId().equals(domainId))
                .findFirst()
                .orElseThrow(() -> new TenantNotFoundException("DOMAIN_NOT_FOUND",
                        "Dominio " + domainId + " non trovato per il tenant " + tenantId));

        tenant.getDomains().remove(domain);
        // Prima la DELETE, poi l'eventuale promozione (stesso motivo di addDomain)
        tenantRepository.flush();
        if (domain.isPrimary() && !tenant.getDomains().isEmpty()) {
            tenant.getDomains().get(0).setPrimary(true);
        }
        tenantRepository.saveAndFlush(tenant);
        log.info("Tenant {} ({}): rimosso dominio {}", tenant.getId(), tenant.getSlug(), domain.getDomain());
    }

    @Override
    @Transactional(readOnly = true)
    public ResolvedTenantDTO resolve(String host) {
        return Optional.ofNullable(DomainNormalizer.normalizeHost(host))
                .flatMap(domainRepository::findByDomain)
                .map(d -> tenantMapper.toResolved(d.getTenant()))
                .orElseThrow(() -> new TenantNotFoundException("TENANT_NOT_FOUND", "Nessun tenant per l'host indicato"));
    }

    private Tenant getTenant(UUID tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new TenantNotFoundException("TENANT_NOT_FOUND", "Tenant " + tenantId + " non trovato"));
    }

    private void ensureDomainFree(String domain) {
        if (domainRepository.existsByDomain(domain)) {
            throw new TenantConflictException("DOMAIN_ALREADY_EXISTS", "Dominio gia' in uso: '" + domain + "'");
        }
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidTenantDataException("INVALID_NAME", "Il nome del negozio e' obbligatorio");
        }
        return name.trim();
    }
}
