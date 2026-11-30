package com.vdobrev.registrygateway.audit;

import com.vdobrev.registrygateway.identity.CheckLogEntry;
import com.vdobrev.registrygateway.identity.IdentityCheckLog;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService implements IdentityCheckLog {

    static final String WRITE_FAILURES = "audit.write.failures";

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditEntryRepository repository;
    private final Counter writeFailures;

    AuditService(AuditEntryRepository repository, MeterRegistry meterRegistry) {
        this.repository = repository;
        this.writeFailures = Counter.builder(WRITE_FAILURES)
                .description("Identity checks whose audit entry could not be stored")
                .register(meterRegistry);
    }

    @Override
    public void record(CheckLogEntry entry) {
        try {
            repository.save(AuditEntry.from(entry));
        } catch (RuntimeException e) {
            writeFailures.increment();
            log.warn("Could not write audit entry for check {}", entry.checkId(), e);
        }
    }

    @Transactional(readOnly = true)
    public Optional<AuditEntry> find(UUID checkId) {
        return repository.findById(checkId);
    }

    @Transactional(readOnly = true)
    public Page<AuditEntry> search(AuditSearch search, Pageable pageable) {
        return repository.findAll(AuditEntrySpecifications.matching(search), pageable);
    }
}
