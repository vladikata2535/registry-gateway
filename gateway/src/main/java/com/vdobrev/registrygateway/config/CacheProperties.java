package com.vdobrev.registrygateway.config;

import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("gateway.cache")
record CacheProperties(Duration ttl, long maxSize) {

    CacheProperties {
        Objects.requireNonNull(ttl, "ttl");
        if (maxSize < 0) {
            throw new IllegalArgumentException("maxSize must not be negative");
        }
    }
}
