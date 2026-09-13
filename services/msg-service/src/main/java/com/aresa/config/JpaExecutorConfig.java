package com.aresa.config;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

/**
 * Bounded executor dedicated to blocking JPA/JDBC calls.
 * WebFlux event-loop threads must never be blocked, so every JPA call
 * has to be off-loaded via {@code Mono.fromCallable(...).subscribeOn(jpaScheduler)}.
 */
@Configuration
public class JpaExecutorConfig {

    @Bean(name = "jpaExecutor", destroyMethod = "shutdown")
    public ThreadPoolTaskExecutor jpaExecutor(
            @Value("${app.jpa-executor.core-pool-size:10}") int corePoolSize,
            @Value("${app.jpa-executor.max-pool-size:20}") int maxPoolSize,
            @Value("${app.jpa-executor.queue-capacity:100}") int queueCapacity,
            @Value("${app.jpa-executor.await-termination-seconds:30}") int awaitTerminationSeconds) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("jpa-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(awaitTerminationSeconds);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

    @Bean(name = "jpaScheduler")
    public Scheduler jpaScheduler(@Qualifier("jpaExecutor") Executor jpaExecutor) {
        return Schedulers.fromExecutor(jpaExecutor);
    }
}
