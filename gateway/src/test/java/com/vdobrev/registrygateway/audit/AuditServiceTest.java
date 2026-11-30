package com.vdobrev.registrygateway.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vdobrev.registrygateway.identity.CheckLogEntry;
import com.vdobrev.registrygateway.identity.CheckOutcome;
import com.vdobrev.registrygateway.identity.CheckOutcome.Completed;
import com.vdobrev.registrygateway.identity.CheckOutcome.Failed;
import com.vdobrev.registrygateway.identity.CheckStatus;
import com.vdobrev.registrygateway.identity.ResultSource;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessResourceFailureException;

class AuditServiceTest {

    private final AuditEntryRepository repository = mock(AuditEntryRepository.class);
    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final AuditService auditService = new AuditService(repository, meterRegistry);

    @Test
    void storesCompletedCheck() {
        var entry = entry(new Completed(CheckStatus.MATCH, ResultSource.CACHE));

        auditService.record(entry);

        var saved = savedEntry();
        assertThat(saved.getId()).isEqualTo(entry.checkId());
        assertThat(saved.getMaskedPersonalNumber()).isEqualTo("******1047");
        assertThat(saved.getDocumentNumberHash()).isEqualTo("a1b2c3");
        assertThat(saved.getStatus()).isEqualTo(AuditStatus.MATCH);
        assertThat(saved.getErrorCode()).isNull();
        assertThat(saved.getSource()).isEqualTo(ResultSource.CACHE);
        assertThat(saved.getLatencyMs()).isEqualTo(250);
        assertThat(saved.getClientIp()).isEqualTo("10.0.0.7");
        assertThat(saved.isNew()).isTrue();
    }

    @Test
    void storesFailedCheckWithErrorCode() {
        auditService.record(entry(new Failed("REGISTRY_TIMEOUT")));

        var saved = savedEntry();
        assertThat(saved.getStatus()).isEqualTo(AuditStatus.FAILED);
        assertThat(saved.getErrorCode()).isEqualTo("REGISTRY_TIMEOUT");
        assertThat(saved.getSource()).isEqualTo(ResultSource.REGISTRY);
    }

    @Test
    void swallowsStorageFailuresSoTheCheckStillCompletes() {
        when(repository.save(any())).thenThrow(new DataAccessResourceFailureException("database is down"));

        assertThatNoException().isThrownBy(() ->
                auditService.record(entry(new Completed(CheckStatus.NOT_FOUND, ResultSource.REGISTRY))));
        assertThat(meterRegistry.counter(AuditService.WRITE_FAILURES).count()).isEqualTo(1);
    }

    private AuditEntry savedEntry() {
        var captor = ArgumentCaptor.forClass(AuditEntry.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    private static CheckLogEntry entry(CheckOutcome outcome) {
        return new CheckLogEntry(UUID.randomUUID(), "******1047", "a1b2c3", outcome, Duration.ofMillis(250),
                "10.0.0.7", Instant.parse("2026-06-15T10:00:00Z"));
    }
}
