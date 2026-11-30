package com.vdobrev.registrygateway.registry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig.SlidingWindowType;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

class ResilientRegistryClientTest {

    private static final RegistryQuery QUERY = new RegistryQuery(UUID.randomUUID(), "8503141047", "645128730");

    private final CircuitBreaker circuitBreaker = CircuitBreaker.of("test", CircuitBreakerConfig.custom()
            .slidingWindowType(SlidingWindowType.COUNT_BASED)
            .slidingWindowSize(4)
            .minimumNumberOfCalls(4)
            .failureRateThreshold(50)
            .recordException(new TransientRegistryFailure())
            .build());

    private final Retry retry = Retry.of("test", RetryConfig.custom()
            .maxAttempts(3)
            .waitDuration(Duration.ofMillis(1))
            .retryOnException(new TransientRegistryFailure())
            .build());

    private final TimeLimiter timeLimiter = TimeLimiter.of(TimeLimiterConfig.custom()
            .timeoutDuration(Duration.ofMillis(100))
            .build());

    @Test
    void returnsRegistryResultWhenCallSucceeds() {
        var client = resilient(query -> Optional.empty());

        assertThat(client.findIdentity(QUERY)).isEmpty();
    }

    @Test
    void retriesTransientFailuresUntilAttemptsAreExhausted() {
        var calls = new AtomicInteger();
        var client = resilient(query -> {
            calls.incrementAndGet();
            throw new RegistryException(RegistryFailure.UNAVAILABLE);
        });

        assertThatThrownBy(() -> client.findIdentity(QUERY))
                .isInstanceOfSatisfying(RegistryException.class,
                        e -> assertThat(e.failure()).isEqualTo(RegistryFailure.UNAVAILABLE));
        assertThat(calls).hasValue(3);
    }

    @Test
    void recoversWhenRetrySucceeds() {
        var calls = new AtomicInteger();
        var client = resilient(query -> {
            if (calls.incrementAndGet() == 1) {
                throw new RegistryException(RegistryFailure.UNAVAILABLE);
            }
            return Optional.empty();
        });

        assertThat(client.findIdentity(QUERY)).isEmpty();
        assertThat(calls).hasValue(2);
    }

    @Test
    void doesNotRetryRejectedRequests() {
        var calls = new AtomicInteger();
        var client = resilient(query -> {
            calls.incrementAndGet();
            throw new RegistryException(RegistryFailure.REQUEST_REJECTED);
        });

        assertThatThrownBy(() -> client.findIdentity(QUERY))
                .isInstanceOfSatisfying(RegistryException.class,
                        e -> assertThat(e.failure()).isEqualTo(RegistryFailure.REQUEST_REJECTED));
        assertThat(calls).hasValue(1);
    }

    @Test
    void reportsTimeoutWhenRegistryIsSlowerThanTimeLimit() {
        var calls = new AtomicInteger();
        var client = resilient(query -> {
            calls.incrementAndGet();
            sleep(Duration.ofSeconds(2));
            return Optional.empty();
        });

        assertThatThrownBy(() -> client.findIdentity(QUERY))
                .isInstanceOfSatisfying(RegistryException.class,
                        e -> assertThat(e.failure()).isEqualTo(RegistryFailure.TIMEOUT));
        assertThat(calls).hasValue(3);
    }

    @Test
    void failsFastOnceCircuitIsOpen() {
        var calls = new AtomicInteger();
        var client = resilient(query -> {
            calls.incrementAndGet();
            throw new RegistryException(RegistryFailure.UNAVAILABLE);
        });
        assertThatThrownBy(() -> client.findIdentity(QUERY)).isInstanceOf(RegistryException.class);
        assertThatThrownBy(() -> client.findIdentity(QUERY)).isInstanceOf(RegistryException.class);
        var callsBeforeOpenCircuit = calls.get();

        assertThatThrownBy(() -> client.findIdentity(QUERY))
                .isInstanceOfSatisfying(RegistryException.class,
                        e -> assertThat(e.failure()).isEqualTo(RegistryFailure.CIRCUIT_OPEN));
        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(calls).hasValue(callsBeforeOpenCircuit);
    }

    @Test
    void doesNotCountRejectedRequestsAsRegistryFailures() {
        var client = resilient(query -> {
            throw new RegistryException(RegistryFailure.REQUEST_REJECTED);
        });

        for (var i = 0; i < 6; i++) {
            assertThatThrownBy(() -> client.findIdentity(QUERY)).isInstanceOf(RegistryException.class);
        }

        assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    private ResilientRegistryClient resilient(RegistryClient delegate) {
        var executor = new SimpleAsyncTaskExecutor("test-");
        executor.setVirtualThreads(true);
        return new ResilientRegistryClient(delegate, timeLimiter, circuitBreaker, retry, executor);
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
