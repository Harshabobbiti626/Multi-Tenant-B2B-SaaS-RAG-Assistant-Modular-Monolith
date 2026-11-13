package com.enterprise.saas.tenant;

import com.enterprise.saas.tenant.context.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantIsolationIntegrationTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Should enforce tenant context boundary and prevent cross-tenant access")
    void shouldEnforceTenantIsolation() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();

        TenantContext.setTenantId(tenantA);
        assertThat(TenantContext.getRequiredTenantId()).isEqualTo(tenantA);

        // Switch to tenant B
        TenantContext.setTenantId(tenantB);
        assertThat(TenantContext.getRequiredTenantId()).isEqualTo(tenantB);
        assertThat(TenantContext.getRequiredTenantId()).isNotEqualTo(tenantA);

        // Clear context
        TenantContext.clear();
        assertThatThrownBy(TenantContext::getRequiredTenantId)
                .isInstanceOf(IllegalStateException.class);
    }
}
