package com.vdobrev.registrygateway.registry;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Status;

class RegistryHealthIndicatorTest {

    private final CircuitBreakerRegistry circuitBreakerRegistry = CircuitBreakerRegistry.ofDefaults();
    private HttpServer registry;

    @BeforeEach
    void startRegistry() throws IOException {
        registry = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        registry.createContext("/ws", exchange -> {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
        });
        registry.start();
    }

    @AfterEach
    void stopRegistry() {
        registry.stop(0);
    }

    @Test
    void reportsUpWhenRegistryAnswersAndCircuitIsClosed() {
        var health = indicatorFor(registryEndpoint()).health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails())
                .containsEntry("reachable", true)
                .containsEntry("circuitBreaker", CircuitBreaker.State.CLOSED);
    }

    @Test
    void reportsDownWhenCircuitIsOpen() {
        var indicator = indicatorFor(registryEndpoint());
        circuitBreakerRegistry.circuitBreaker(RegistryClientConfig.RESILIENCE_INSTANCE).transitionToOpenState();

        var health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("circuitBreaker", CircuitBreaker.State.OPEN);
    }

    @Test
    void reportsDownWhenRegistryIsUnreachable() {
        var endpoint = registryEndpoint();
        registry.stop(0);

        var health = indicatorFor(endpoint).health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("reachable", false);
    }

    private URI registryEndpoint() {
        return URI.create("http://localhost:" + registry.getAddress().getPort() + "/ws");
    }

    private RegistryHealthIndicator indicatorFor(URI endpoint) {
        var properties = new RegistryProperties(endpoint, Duration.ofMillis(500), Duration.ofSeconds(1));
        return new RegistryHealthIndicator(circuitBreakerRegistry, properties);
    }
}
