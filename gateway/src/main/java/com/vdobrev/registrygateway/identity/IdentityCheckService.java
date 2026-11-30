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
    private final Clock clock;

    public IdentityCheckService(RegistryClient registryClient, Clock clock) {
        this.registryClient = registryClient;
        this.clock = clock;
    }

    public IdentityCheckResult check(IdentityQuery query) {
        var checkId = UUID.randomUUID();
        var record = registryClient.findIdentity(query.toRegistryQuery(checkId));
        return new IdentityCheckResult(
                checkId,
                statusOf(record),
                query.personalNumber(),
                record.orElse(null),
                ResultSource.REGISTRY,
                clock.instant());
    }

    private CheckStatus statusOf(Optional<RegistryRecord> record) {
        return record
                .map(found -> CheckStatus.of(found, LocalDate.now(clock)))
                .orElse(CheckStatus.NOT_FOUND);
    }
}
