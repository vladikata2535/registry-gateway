package com.vdobrev.registrygateway.registry;

public enum RegistryFailure {
    TIMEOUT(true),
    UNAVAILABLE(true),
    CIRCUIT_OPEN(false),
    REQUEST_REJECTED(false);

    private final boolean transientFailure;

    RegistryFailure(boolean transientFailure) {
        this.transientFailure = transientFailure;
    }

    public boolean isTransient() {
        return transientFailure;
    }

    public String code() {
        return "REGISTRY_" + name();
    }
}
