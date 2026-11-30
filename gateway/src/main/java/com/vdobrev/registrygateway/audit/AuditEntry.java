package com.vdobrev.registrygateway.audit;

import com.vdobrev.registrygateway.identity.CheckLogEntry;
import com.vdobrev.registrygateway.identity.CheckOutcome.Completed;
import com.vdobrev.registrygateway.identity.CheckOutcome.Failed;
import com.vdobrev.registrygateway.identity.ResultSource;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "identity_check")
public class AuditEntry implements Persistable<UUID> {

    @Id
    private UUID id;

    private String maskedPersonalNumber;

    private String documentNumberHash;

    @Enumerated(EnumType.STRING)
    private AuditStatus status;

    private String errorCode;

    @Enumerated(EnumType.STRING)
    private ResultSource source;

    private long latencyMs;

    private String clientIp;

    private Instant createdAt;

    @Transient
    private boolean persisted;

    protected AuditEntry() {
    }

    private AuditEntry(CheckLogEntry entry, AuditStatus status, String errorCode, ResultSource source) {
        this.id = entry.checkId();
        this.maskedPersonalNumber = entry.maskedPersonalNumber();
        this.documentNumberHash = entry.documentNumberHash();
        this.status = status;
        this.errorCode = errorCode;
        this.source = source;
        this.latencyMs = entry.latency().toMillis();
        this.clientIp = entry.clientIp();
        this.createdAt = entry.checkedAt();
    }

    public static AuditEntry from(CheckLogEntry entry) {
        return switch (entry.outcome()) {
            case Completed(var status, var source) -> new AuditEntry(entry, AuditStatus.from(status), null, source);
            case Failed(var errorCode) -> new AuditEntry(entry, AuditStatus.FAILED, errorCode, ResultSource.REGISTRY);
        };
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return !persisted;
    }

    @PostLoad
    @PostPersist
    void markPersisted() {
        persisted = true;
    }

    public String getMaskedPersonalNumber() {
        return maskedPersonalNumber;
    }

    public String getDocumentNumberHash() {
        return documentNumberHash;
    }

    public AuditStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public ResultSource getSource() {
        return source;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public String getClientIp() {
        return clientIp;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
