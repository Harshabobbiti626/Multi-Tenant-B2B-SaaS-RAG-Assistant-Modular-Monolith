package com.enterprise.saas.tenant.model;

import lombok.Getter;

@Getter
public enum TenantTier {
    FREE(100L, 50),            // 100MB storage, 50 queries/hour
    PRO(5000L, 1000),          // 5GB storage, 1000 queries/hour
    ENTERPRISE(100000L, 10000); // 100GB storage, 10000 queries/hour

    private final long maxStorageMb;
    private final int queriesPerHour;

    TenantTier(long maxStorageMb, int queriesPerHour) {
        this.maxStorageMb = maxStorageMb;
        this.queriesPerHour = queriesPerHour;
    }
}

