package com.enterprise.saas.scheduler.config;

import com.enterprise.saas.scheduler.job.OrphanDocumentCleanupJob;
import com.enterprise.saas.scheduler.job.TenantStorageAuditJob;
import org.quartz.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuartzSchedulerConfig {

    @Bean
    public JobDetail orphanCleanupJobDetail() {
        return JobBuilder.newJob(OrphanDocumentCleanupJob.class)
                .withIdentity("orphanDocumentCleanupJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger orphanCleanupTrigger(JobDetail orphanCleanupJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(orphanCleanupJobDetail)
                .withIdentity("orphanDocumentCleanupTrigger")
                .withSchedule(SimpleScheduleBuilder.repeatHourlyForever(1))
                .build();
    }

    @Bean
    public JobDetail storageAuditJobDetail() {
        return JobBuilder.newJob(TenantStorageAuditJob.class)
                .withIdentity("tenantStorageAuditJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger storageAuditTrigger(JobDetail storageAuditJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(storageAuditJobDetail)
                .withIdentity("tenantStorageAuditTrigger")
                .withSchedule(CronScheduleBuilder.dailyAtHourAndMinute(2, 0)) // 2:00 AM daily
                .build();
    }
}

