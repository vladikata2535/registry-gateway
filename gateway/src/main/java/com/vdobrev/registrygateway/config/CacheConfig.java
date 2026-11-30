package com.vdobrev.registrygateway.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class CacheConfig {

    @Bean
    Cache<String, RegistryRecord> identityRecordCache(CacheProperties properties, MeterRegistry meterRegistry) {
        Cache<String, RegistryRecord> cache = Caffeine.newBuilder()
                .expireAfterWrite(properties.ttl())
                .maximumSize(properties.maxSize())
                .recordStats()
                .build();
        return CaffeineCacheMetrics.monitor(meterRegistry, cache, "identity-records");
    }
}
