package com.vdobrev.registrygateway.audit;

import java.time.Instant;
import org.springframework.lang.Nullable;

public record AuditSearch(@Nullable Instant from, @Nullable Instant to, @Nullable AuditStatus status) {
}
