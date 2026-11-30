package com.vdobrev.registrygateway.identity;

import com.vdobrev.registrygateway.registry.RegistryRecord;
import java.time.Instant;
import java.util.UUID;
import org.springframework.lang.Nullable;

public record IdentityCheckResult(
        UUID checkId,
        CheckStatus status,
        PersonalNumber personalNumber,
        @Nullable RegistryRecord record,
        ResultSource source,
        Instant checkedAt) {
}
