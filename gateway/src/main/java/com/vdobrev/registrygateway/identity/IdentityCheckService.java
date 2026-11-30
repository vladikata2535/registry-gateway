package com.vdobrev.registrygateway.identity;

import com.vdobrev.registrygateway.registry.RegistryClient;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class IdentityCheckService {

    private final RegistryClient registryClient;
    private final IdentityCache cache;
    private final Clock clock;

    IdentityCheckService(RegistryClient registryClient, IdentityCache cache, Clock clock) {
        this.registryClient = registryClient;
        this.cache = cache;
        this.clock = clock;
    }

    public IdentityCheckResult check(IdentityQuery query) {
        var checkId = UUID.randomUUID();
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

    private CheckStatus statusOf(Optional<RegistryRecord> record) {
        return record.map(this::statusOf).orElse(CheckStatus.NOT_FOUND);
    }

    private CheckStatus statusOf(RegistryRecord record) {
        return CheckStatus.of(record, LocalDate.now(clock));
    }
}
