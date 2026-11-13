package com.enterprise.saas.tenant.context;

import java.util.Optional;
import java.util.UUID;

/**
 * ThreadLocal context holder for active tenant isolation.
 * Automatically cleared at request lifecycle termination to prevent thread
 * contamination.
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT_TENANT = new ThreadLocal<>();

    private TenantContext() {
        // Utility class
    }

    public static void setTenantId(UUID tenantId) {
        CURRENT_TENANT.set(tenantId);
    }

    public static Optional<UUID> getTenantId() {
        return Optional.ofNullable(CURRENT_TENANT.get());
    }

    public static UUID getRequiredTenantId() {
        return getTenantId()
                .orElseThrow(() -> new IllegalStateException("No active tenant context found for current operation"));
    }

    public static void clear() {
        CURRENT_TENANT.remove();
    }
}
