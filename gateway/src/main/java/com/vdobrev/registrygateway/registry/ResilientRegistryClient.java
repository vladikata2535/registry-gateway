package com.vdobrev.registrygateway.registry;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import java.util.Optional;
import java.util.concurrent.TimeoutException;
import org.springframework.core.task.AsyncTaskExecutor;

final class ResilientRegistryClient implements RegistryClient {

    private final RegistryClient delegate;
    private final TimeLimiter timeLimiter;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;
    private final AsyncTaskExecutor executor;

    ResilientRegistryClient(
            RegistryClient delegate,
            TimeLimiter timeLimiter,
            CircuitBreaker circuitBreaker,
            Retry retry,
            AsyncTaskExecutor executor) {
        this.delegate = delegate;
        this.timeLimiter = timeLimiter;
        this.circuitBreaker = circuitBreaker;
        this.retry = retry;
        this.executor = executor;
    }

    @Override
    public Optional<RegistryRecord> findIdentity(RegistryQuery query) {
        var guarded = CircuitBreaker.decorateCallable(circuitBreaker, () -> callWithTimeLimit(query));
        var retried = Retry.decorateCallable(retry, guarded);
        try {
            return retried.call();
        } catch (RegistryException e) {
            throw e;
        } catch (CallNotPermittedException e) {
            throw new RegistryException(RegistryFailure.CIRCUIT_OPEN, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RegistryException(RegistryFailure.UNAVAILABLE, e);
        } catch (Exception e) {
            throw new RegistryException(RegistryFailure.UNAVAILABLE, e);
        }
    }

    private Optional<RegistryRecord> callWithTimeLimit(RegistryQuery query) throws Exception {
        try {
            return timeLimiter.executeFutureSupplier(() -> executor.submit(() -> delegate.findIdentity(query)));
        } catch (TimeoutException e) {
            throw new RegistryException(RegistryFailure.TIMEOUT, e);
        }
    }
}
