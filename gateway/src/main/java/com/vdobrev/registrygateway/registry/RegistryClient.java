package com.vdobrev.registrygateway.registry;

import java.util.Optional;

public interface RegistryClient {

    Optional<RegistryRecord> findIdentity(RegistryQuery query);
}
