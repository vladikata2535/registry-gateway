package com.vdobrev.registrygateway.audit;

import com.vdobrev.registrygateway.identity.CheckLogEntry;
import com.vdobrev.registrygateway.identity.IdentityCheckLog;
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

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditEntryRepository repository;

    AuditService(AuditEntryRepository repository) {
        this.repository = repository;
    }

    @Override
    public void record(CheckLogEntry entry) {
        try {
            repository.save(AuditEntry.from(entry));
        } catch (RuntimeException e) {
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
