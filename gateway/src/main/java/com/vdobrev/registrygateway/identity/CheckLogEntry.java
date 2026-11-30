package com.vdobrev.registrygateway.identity;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.lang.Nullable;

public record CheckLogEntry(
        UUID checkId,
        String maskedPersonalNumber,
        String documentNumberHash,
        CheckOutcome outcome,
        Duration latency,
        @Nullable String clientIp,
        Instant checkedAt) {
}
