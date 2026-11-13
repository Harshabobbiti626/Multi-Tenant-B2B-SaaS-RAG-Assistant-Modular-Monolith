package com.enterprise.saas.tenant.context;

import org.springframework.core.task.TaskDecorator;
import org.springframework.lang.NonNull;

import java.util.UUID;

/**
 * Propagates TenantContext across asynchronous task execution boundaries.
 */
public class TenantTaskDecorator implements TaskDecorator {

    @Override
    @NonNull
    public Runnable decorate(@NonNull Runnable runnable) {
        UUID tenantId = TenantContext.getTenantId().orElse(null);
        return () -> {
            try {
                if (tenantId != null) {
                    TenantContext.setTenantId(tenantId);
                }
                runnable.run();
            } finally {
                TenantContext.clear();
            }
        };
    }
}

