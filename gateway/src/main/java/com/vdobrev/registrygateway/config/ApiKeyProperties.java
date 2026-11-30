package com.vdobrev.registrygateway.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("gateway.security")
record ApiKeyProperties(List<String> apiKeys) {

    ApiKeyProperties {
        apiKeys = apiKeys == null ? List.of() : apiKeys.stream().filter(key -> !key.isBlank()).toList();
        if (apiKeys.isEmpty()) {
            throw new IllegalArgumentException("gateway.security.api-keys must contain at least one key");
        }
    }

    @Override
    public String toString() {
        return "ApiKeyProperties[apiKeys=" + apiKeys.size() + " configured]";
    }
}
