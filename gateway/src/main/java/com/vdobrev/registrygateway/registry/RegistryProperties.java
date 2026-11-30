package com.vdobrev.registrygateway.registry;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("registry")
public record RegistryProperties(URI endpoint, Duration connectTimeout, Duration readTimeout) {

    public RegistryProperties {
        Objects.requireNonNull(endpoint, "endpoint");
        Objects.requireNonNull(connectTimeout, "connectTimeout");
        Objects.requireNonNull(readTimeout, "readTimeout");
    }
}
