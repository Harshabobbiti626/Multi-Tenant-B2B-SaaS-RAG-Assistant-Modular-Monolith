package com.enterprise.saas.tenant.service;

import com.enterprise.saas.tenant.dto.CreateTenantRequest;
import com.enterprise.saas.tenant.dto.TenantDto;
import com.enterprise.saas.tenant.model.Tenant;
import com.enterprise.saas.tenant.model.TenantStatus;
import com.enterprise.saas.tenant.model.TenantTier;
import com.enterprise.saas.tenant.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;

    @Override
    @Transactional
    public TenantDto createTenant(CreateTenantRequest request) {
        if (tenantRepository.existsBySlug(request.slug())) {
            throw new IllegalArgumentException("Tenant with slug '" + request.slug() + "' already exists");
        }

        TenantTier tier = request.tier() != null ? request.tier() : TenantTier.PRO;
        Tenant tenant = Tenant.builder()
                .name(request.name())
                .slug(request.slug())
                .tier(tier)
                .status(TenantStatus.ACTIVE)
                .maxStorageMb(tier.getMaxStorageMb())
                .currentStorageBytes(0L)
                .build();

        Tenant saved = tenantRepository.save(tenant);
        log.info("Provisioned new tenant: {} (id: {}) with tier: {}", saved.getSlug(), saved.getId(), saved.getTier());
        return TenantDto.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TenantDto getTenantById(UUID tenantId) {
        return tenantRepository.findById(tenantId)
                .map(TenantDto::fromEntity)
                .orElseThrow(() -> new NoSuchElementException("Tenant not found with id: " + tenantId));
    }

    @Override
    @Transactional(readOnly = true)
    public TenantDto getTenantBySlug(String slug) {
        return tenantRepository.findBySlug(slug)
                .map(TenantDto::fromEntity)
                .orElseThrow(() -> new NoSuchElementException("Tenant not found with slug: " + slug));
    }

    @Override
    @Transactional(readOnly = true)
    public void validateStorageCapacity(UUID tenantId, long additionalBytes) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new NoSuchElementException("Tenant not found: " + tenantId));

        long maxAllowedBytes = tenant.getMaxStorageMb() * 1024 * 1024;
        if (tenant.getCurrentStorageBytes() + additionalBytes > maxAllowedBytes) {
            throw new IllegalStateException(String.format(
                "Tenant storage quota exceeded. Current: %d MB, Max: %d MB",
                tenant.getCurrentStorageBytes() / (1024 * 1024),
                tenant.getMaxStorageMb()
            ));
        }
    }

    @Override
    @Transactional
    public void recordStorageUsage(UUID tenantId, long bytesDelta) {
        tenantRepository.updateStorageUsage(tenantId, bytesDelta);
    }
}

