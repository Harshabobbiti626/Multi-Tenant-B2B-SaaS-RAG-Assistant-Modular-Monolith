package com.enterprise.saas.tenant.dto;

import com.enterprise.saas.tenant.model.Tenant;
import com.enterprise.saas.tenant.model.TenantStatus;
import com.enterprise.saas.tenant.model.TenantTier;

import java.time.Instant;
import java.util.UUID;

public record TenantDto(
        UUID id,
        String slug,
        String name,
        TenantStatus status,
        TenantTier tier,
        Long maxStorageMb,
        Long currentStorageBytes,
        Instant createdAt) {
    public static TenantDto fromEntity(Tenant tenant) {
        return new TenantDto(
                tenant.getId(),
                tenant.getSlug(),
                tenant.getName(),
                tenant.getStatus(),
                tenant.getTier(),
                tenant.getMaxStorageMb(),
                tenant.getCurrentStorageBytes(),
                tenant.getCreatedAt());
    }
}
