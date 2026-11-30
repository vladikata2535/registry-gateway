package com.vdobrev.registrygateway.identity;

import com.github.benmanes.caffeine.cache.Cache;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class IdentityCache {

    private final Cache<String, RegistryRecord> cache;
    private final IdentityHasher hasher;

    IdentityCache(Cache<String, RegistryRecord> identityRecordCache, IdentityHasher hasher) {
        this.cache = identityRecordCache;
        this.hasher = hasher;
    }

    Optional<RegistryRecord> find(IdentityQuery query) {
        return Optional.ofNullable(cache.getIfPresent(hasher.identityKey(query)));
    }

    void store(IdentityQuery query, RegistryRecord record) {
        cache.put(hasher.identityKey(query), record);
    }
}
