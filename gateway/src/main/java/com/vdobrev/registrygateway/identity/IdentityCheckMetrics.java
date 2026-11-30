package com.vdobrev.registrygateway.identity;

import com.vdobrev.registrygateway.identity.CheckOutcome.Completed;
import com.vdobrev.registrygateway.identity.CheckOutcome.Failed;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import org.springframework.stereotype.Component;

@Component
class IdentityCheckMetrics {

    static final String CHECKS = "identity.checks";

    private static final String NO_ERROR = "none";

    private final MeterRegistry meterRegistry;

    IdentityCheckMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    void record(CheckOutcome outcome) {
        var tags = switch (outcome) {
            case Completed(var status, var source) -> tags(status.name(), source.name(), NO_ERROR);
            case Failed(var errorCode) -> tags("FAILED", ResultSource.REGISTRY.name(), errorCode);
        };
        meterRegistry.counter(CHECKS, tags).increment();
    }

    private static Tags tags(String status, String source, String error) {
        return Tags.of("status", status, "source", source, "error", error);
    }
}
