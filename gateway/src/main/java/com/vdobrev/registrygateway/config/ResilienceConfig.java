package com.vdobrev.registrygateway.config;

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
        return executor;
    }
}
