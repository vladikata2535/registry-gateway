package com.vdobrev.registrygateway.registry;

import java.util.Objects;
import java.util.UUID;

public record RegistryQuery(UUID requestId, String personalNumber, String documentNumber) {

    public RegistryQuery {
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(personalNumber, "personalNumber");
        Objects.requireNonNull(documentNumber, "documentNumber");
    }

    @Override
    public String toString() {
        return "RegistryQuery[requestId=" + requestId + "]";
    }
}
