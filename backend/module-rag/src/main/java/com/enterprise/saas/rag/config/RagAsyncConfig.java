package com.enterprise.saas.rag.config;

import com.enterprise.saas.tenant.context.TenantTaskDecorator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class RagAsyncConfig {

    @Bean(name = "ragStreamExecutor")
    public Executor ragStreamExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(8);
        executor.setMaxPoolSize(32);
        executor.setQueueCapacity(250);
        executor.setThreadNamePrefix("rag-stream-");
        executor.setTaskDecorator(new TenantTaskDecorator());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}

