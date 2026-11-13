package com.enterprise.saas.tenant;

import com.enterprise.saas.tenant.context.TenantContext;
import com.enterprise.saas.tenant.context.TenantTaskDecorator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantContextTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Should store and retrieve tenant ID in current thread")
    void shouldStoreAndRetrieveTenantId() {
        UUID tenantId = UUID.randomUUID();
        TenantContext.setTenantId(tenantId);

        assertThat(TenantContext.getTenantId()).isPresent().contains(tenantId);
        assertThat(TenantContext.getRequiredTenantId()).isEqualTo(tenantId);
    }

    @Test
    @DisplayName("Should throw when required tenant ID is missing")
    void shouldThrowWhenRequiredTenantIdMissing() {
        assertThatThrownBy(TenantContext::getRequiredTenantId)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No active tenant context found");
    }

    @Test
    @DisplayName("TenantTaskDecorator should propagate context across thread boundaries")
    void shouldPropagateContextAcrossThreads() throws InterruptedException {
        UUID tenantId = UUID.randomUUID();
        TenantContext.setTenantId(tenantId);

        TenantTaskDecorator decorator = new TenantTaskDecorator();
        AtomicReference<UUID> capturedInWorker = new AtomicReference<>();

        Runnable decorated = decorator.decorate(() -> {
            capturedInWorker.set(TenantContext.getTenantId().orElse(null));
        });

        Thread worker = new Thread(decorated);
        worker.start();
        worker.join();

        assertThat(capturedInWorker.get()).isEqualTo(tenantId);
        // Original thread still has it
        assertThat(TenantContext.getTenantId()).contains(tenantId);
    }
}

