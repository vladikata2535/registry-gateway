package com.vdobrev.registrygateway.api;

import com.vdobrev.registrygateway.audit.AuditEntry;
import com.vdobrev.registrygateway.audit.AuditStatus;
import com.vdobrev.registrygateway.identity.ResultSource;
import java.time.Instant;
import java.util.UUID;

record StoredCheckResponse(
        UUID checkId,
        AuditStatus status,
        String personalNumber,
        ResultSource source,
        String errorCode,
        long latencyMs,
        Instant checkedAt) {

    static StoredCheckResponse from(AuditEntry entry) {
        return new StoredCheckResponse(
                entry.getId(),
                entry.getStatus(),
                entry.getMaskedPersonalNumber(),
                entry.getSource(),
                entry.getErrorCode(),
                entry.getLatencyMs(),
                entry.getCreatedAt());
    }
}
