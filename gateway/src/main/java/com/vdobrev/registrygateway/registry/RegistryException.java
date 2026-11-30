package com.vdobrev.registrygateway.registry;

public class RegistryException extends RuntimeException {

    private final RegistryFailure failure;

    public RegistryException(RegistryFailure failure) {
        super(failure.code());
        this.failure = failure;
    }

    public RegistryException(RegistryFailure failure, Throwable cause) {
        super(failure.code(), cause);
        this.failure = failure;
    }

    public RegistryFailure failure() {
        return failure;
    }

    public static boolean isTransient(Throwable throwable) {
        return throwable instanceof RegistryException exception && exception.failure.isTransient();
    }
}
