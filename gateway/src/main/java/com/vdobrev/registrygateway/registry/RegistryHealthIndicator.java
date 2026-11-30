package com.vdobrev.registrygateway.registry;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("registry")
class RegistryHealthIndicator implements HealthIndicator {

    private static final int SERVER_ERROR = 500;

    private final CircuitBreaker circuitBreaker;
    private final HttpClient httpClient;
    private final URI endpoint;
    private final Duration timeout;

    RegistryHealthIndicator(CircuitBreakerRegistry circuitBreakerRegistry, RegistryProperties properties) {
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker(RegistryClientConfig.RESILIENCE_INSTANCE);
        this.timeout = properties.connectTimeout();
        this.endpoint = properties.endpoint();
        this.httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    @Override
    public Health health() {
        var circuitState = circuitBreaker.getState();
        var reachable = isReachable();
        var health = reachable && circuitState != CircuitBreaker.State.OPEN ? Health.up() : Health.down();
        return health
                .withDetail("reachable", reachable)
                .withDetail("circuitBreaker", circuitState)
                .build();
    }

    private boolean isReachable() {
        var request = HttpRequest.newBuilder(endpoint).timeout(timeout).GET().build();
        try {
            return httpClient.send(request, BodyHandlers.discarding()).statusCode() < SERVER_ERROR;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
