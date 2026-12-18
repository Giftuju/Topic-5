package com.campus.courseqa.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Configures the bounded thread pool that processes uploaded documents in the background.
 * A bounded pool protects the server from being overwhelmed by many simultaneous uploads.
 */
@Configuration
public class AsyncConfig {

    public static final String DOCUMENT_TASK_EXECUTOR = "documentTaskExecutor";

    @Bean(name = DOCUMENT_TASK_EXECUTOR)
    public TaskExecutor documentTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("doc-proc-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
