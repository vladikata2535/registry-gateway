package com.vdobrev.registrygateway.registry;

import java.util.function.Predicate;

public class TransientRegistryFailure implements Predicate<Throwable> {

    @Override
    public boolean test(Throwable throwable) {
        return throwable instanceof RegistryException exception && exception.failure().isTransient();
    }
}
