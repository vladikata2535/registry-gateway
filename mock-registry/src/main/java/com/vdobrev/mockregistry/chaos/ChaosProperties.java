package com.vdobrev.mockregistry.chaos;

import java.time.Duration;
import java.util.Objects;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("registry.chaos")
public record ChaosProperties(
        Duration minLatency,
        Duration maxLatency,
        double faultRate,
        String timeoutPersonalNumber,
        Duration timeoutDelay) {

    public ChaosProperties {
        Objects.requireNonNull(minLatency, "minLatency");
        Objects.requireNonNull(maxLatency, "maxLatency");
        Objects.requireNonNull(timeoutDelay, "timeoutDelay");
        if (minLatency.compareTo(maxLatency) > 0) {
            throw new IllegalArgumentException("minLatency must not exceed maxLatency");
        }
        if (faultRate < 0 || faultRate > 1) {
            throw new IllegalArgumentException("faultRate must be between 0 and 1");
        }
    }
}
