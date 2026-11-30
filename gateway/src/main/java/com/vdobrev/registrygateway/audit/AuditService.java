package com.vdobrev.registrygateway.audit;

import com.vdobrev.registrygateway.identity.CheckLogEntry;
import com.vdobrev.registrygateway.identity.IdentityCheckLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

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
}
