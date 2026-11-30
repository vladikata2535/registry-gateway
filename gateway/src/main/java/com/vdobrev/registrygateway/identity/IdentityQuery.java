package com.vdobrev.registrygateway.identity;

import com.vdobrev.registrygateway.registry.RegistryQuery;
import java.util.Objects;
import java.util.UUID;

public record IdentityQuery(PersonalNumber personalNumber, String documentNumber) {

    public IdentityQuery {
        Objects.requireNonNull(personalNumber, "personalNumber");
        Objects.requireNonNull(documentNumber, "documentNumber");
    }

    RegistryQuery toRegistryQuery(UUID requestId) {
        return new RegistryQuery(requestId, personalNumber.value(), documentNumber);
    }

    @Override
    public String toString() {
        return "IdentityQuery[personalNumber=" + personalNumber.masked() + "]";
    }
}
