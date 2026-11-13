package com.enterprise.saas.scheduler.job;

import com.enterprise.saas.tenant.model.Tenant;
import com.enterprise.saas.tenant.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@DisallowConcurrentExecution
@RequiredArgsConstructor
public class TenantStorageAuditJob implements Job {

    private final TenantRepository tenantRepository;

    @Override
    @Transactional(readOnly = true)
    public void execute(JobExecutionContext context) {
        log.info("Executing TenantStorageAuditJob...");
        List<Tenant> tenants = tenantRepository.findAll();
        for (Tenant tenant : tenants) {
            long usedMb = tenant.getCurrentStorageBytes() / (1024 * 1024);
            double pct = (double) usedMb / Math.max(1, tenant.getMaxStorageMb()) * 100.0;
            if (pct >= 85.0) {
                log.warn("Storage alert for tenant {}: {}MB used of {}MB ({}%)",
                        tenant.getSlug(), usedMb, tenant.getMaxStorageMb(), String.format("%.1f", pct));
            }
        }
    }
}

