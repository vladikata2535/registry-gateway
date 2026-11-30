package com.vdobrev.registrygateway.identity;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("gateway.hashing")
public record HashingProperties(String secret) {

    private static final int MINIMUM_SECRET_LENGTH = 16;

    public HashingProperties {
        if (secret == null || secret.length() < MINIMUM_SECRET_LENGTH) {
            throw new IllegalArgumentException(
                    "gateway.hashing.secret must be at least " + MINIMUM_SECRET_LENGTH + " characters");
        }
    }

    @Override
    public String toString() {
        return "HashingProperties[secret=***]";
    }
}
