package com.vdobrev.registrygateway.audit;

import com.vdobrev.registrygateway.identity.CheckStatus;

public enum AuditStatus {
    MATCH,
    DOCUMENT_INVALID,
    NOT_FOUND,
    FAILED;

    static AuditStatus from(CheckStatus status) {
        return switch (status) {
            case MATCH -> MATCH;
            case DOCUMENT_INVALID -> DOCUMENT_INVALID;
            case NOT_FOUND -> NOT_FOUND;
        };
    }
}
