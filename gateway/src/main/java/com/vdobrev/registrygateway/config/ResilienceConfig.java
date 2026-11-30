package com.vdobrev.registrygateway.config;

import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

@Configuration(proxyBeanMethods = false)
class ResilienceConfig {

    @Bean
    AsyncTaskExecutor registryCallExecutor() {
        var executor = new SimpleAsyncTaskExecutor("registry-call-");
        executor.setVirtualThreads(true);
        executor.setTaskDecorator(ResilienceConfig::withCallerMdc);
        return executor;
    }

    private static Runnable withCallerMdc(Runnable task) {
        var callerContext = MDC.getCopyOfContextMap();
        return () -> {
            if (callerContext != null) {
                MDC.setContextMap(callerContext);
            }
            try {
                task.run();
            } finally {
                MDC.clear();
            }
        };
    }
}
