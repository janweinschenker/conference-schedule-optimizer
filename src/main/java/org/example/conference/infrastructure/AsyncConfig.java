package org.example.conference.infrastructure;

import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.lang.reflect.Method;
import java.util.concurrent.Executor;

/**
 * Configures the executor backing {@code @Async} methods (e.g.
 * {@link org.example.conference.application.workflow.PlanningSolutionWorkflow#createPlanningSolution()}).
 * <p>
 * Without this, Spring falls back to {@link org.springframework.core.task.SimpleAsyncTaskExecutor},
 * which spawns a brand-new, unbounded thread per invocation instead of reusing a pool.
 */
@Configuration
@Slf4j
public class AsyncConfig implements AsyncConfigurer {

    @Override
    @Bean(name = "applicationTaskExecutor")
    public Executor getAsyncExecutor() {
        final ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("async-");
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(50);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }

    /**
     * {@code void}-returning {@code @Async} methods (fire-and-forget) don't propagate exceptions
     * to the caller, so without this handler failures would be silently swallowed.
     */
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (final Throwable ex, final Method method, final Object... params) ->
                log.error("Uncaught exception in async method '{}'", method.getName(), ex);
    }
}

