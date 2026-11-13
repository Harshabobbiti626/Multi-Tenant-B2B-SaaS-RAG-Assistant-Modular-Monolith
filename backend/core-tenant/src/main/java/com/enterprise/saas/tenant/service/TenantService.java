package com.enterprise.saas.tenant.service;

import com.enterprise.saas.tenant.dto.CreateTenantRequest;
import com.enterprise.saas.tenant.dto.TenantDto;

import java.util.UUID;

public interface TenantService {
    TenantDto createTenant(CreateTenantRequest request);
    TenantDto getTenantById(UUID tenantId);
    TenantDto getTenantBySlug(String slug);
    void validateStorageCapacity(UUID tenantId, long additionalBytes);
    void recordStorageUsage(UUID tenantId, long bytesDelta);
}

