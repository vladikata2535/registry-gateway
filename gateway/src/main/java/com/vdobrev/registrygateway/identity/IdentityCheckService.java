package com.vdobrev.registrygateway.identity;

import com.vdobrev.registrygateway.identity.CheckOutcome.Completed;
import com.vdobrev.registrygateway.identity.CheckOutcome.Failed;
import com.vdobrev.registrygateway.registry.RegistryClient;
import com.vdobrev.registrygateway.registry.RegistryException;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

@Service
public class IdentityCheckService {

    private final RegistryClient registryClient;
    private final IdentityCache cache;
    private final IdentityHasher hasher;
    private final IdentityCheckLog checkLog;
    private final IdentityCheckMetrics metrics;
    private final Clock clock;

    IdentityCheckService(
            RegistryClient registryClient,
            IdentityCache cache,
            IdentityHasher hasher,
            IdentityCheckLog checkLog,
            IdentityCheckMetrics metrics,
            Clock clock) {
        this.registryClient = registryClient;
        this.cache = cache;
        this.hasher = hasher;
        this.checkLog = checkLog;
        this.metrics = metrics;
        this.clock = clock;
    }

    public IdentityCheckResult check(IdentityQuery query, @Nullable String clientIp) {
        var checkId = UUID.randomUUID();
        var startedAt = System.nanoTime();
        try {
            var result = perform(checkId, query);
            complete(checkId, query, new Completed(result.status(), result.source()), startedAt, clientIp);
            return result;
        } catch (RegistryException e) {
            complete(checkId, query, new Failed(e.failure().code()), startedAt, clientIp);
            throw e;
        }
    }

    private void complete(UUID checkId, IdentityQuery query, CheckOutcome outcome, long startedAt,
            String clientIp) {
        metrics.record(outcome);
        log(checkId, query, outcome, startedAt, clientIp);
    }

    private IdentityCheckResult perform(UUID checkId, IdentityQuery query) {
        var cached = cache.find(query);
        var source = cached.isPresent() ? ResultSource.CACHE : ResultSource.REGISTRY;
        var record = cached.isPresent() ? cached : fetchFromRegistry(checkId, query);
        return new IdentityCheckResult(
                checkId,
                statusOf(record),
                query.personalNumber(),
                record.orElse(null),
                source,
                clock.instant());
    }

    private Optional<RegistryRecord> fetchFromRegistry(UUID checkId, IdentityQuery query) {
        var record = registryClient.findIdentity(query.toRegistryQuery(checkId));
        record.filter(found -> statusOf(found) == CheckStatus.MATCH)
                .ifPresent(found -> cache.store(query, found));
        return record;
    }

    private void log(UUID checkId, IdentityQuery query, CheckOutcome outcome, long startedAt, String clientIp) {
        checkLog.record(new CheckLogEntry(
                checkId,
                query.personalNumber().masked(),
                hasher.documentKey(query.documentNumber()),
                outcome,
                Duration.ofNanos(System.nanoTime() - startedAt),
                clientIp,
                clock.instant()));
    }

    private CheckStatus statusOf(Optional<RegistryRecord> record) {
        return record.map(this::statusOf).orElse(CheckStatus.NOT_FOUND);
    }

    private CheckStatus statusOf(RegistryRecord record) {
        return CheckStatus.of(record, LocalDate.now(clock));
    }
}
