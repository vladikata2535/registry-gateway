package com.vdobrev.registrygateway.identity;

import com.vdobrev.registrygateway.registry.RegistryRecord;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentStatus;
import java.time.LocalDate;

public enum CheckStatus {
    MATCH,
    DOCUMENT_INVALID,
    NOT_FOUND;

    static CheckStatus of(RegistryRecord record, LocalDate today) {
        var document = record.document();
        var usable = document.status() == DocumentStatus.VALID && !document.validUntil().isBefore(today);
        return usable ? MATCH : DOCUMENT_INVALID;
    }
}
