package com.vdobrev.registrygateway.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.vdobrev.registrygateway.identity.CheckOutcome.Completed;
import com.vdobrev.registrygateway.identity.CheckOutcome.Failed;
import com.vdobrev.registrygateway.registry.RegistryClient;
import com.vdobrev.registrygateway.registry.RegistryException;
import com.vdobrev.registrygateway.registry.RegistryFailure;
import com.vdobrev.registrygateway.registry.RegistryQuery;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import com.vdobrev.registrygateway.registry.RegistryRecord.Document;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentStatus;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentType;
import com.vdobrev.registrygateway.registry.RegistryRecord.Person;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class IdentityCheckServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-15T10:00:00Z");
    private static final IdentityQuery QUERY = new IdentityQuery(new PersonalNumber("8503141047"), "645128730");
    private static final String CLIENT_IP = "10.0.0.7";

    private final RegistryClient registryClient = mock(RegistryClient.class);
    private final IdentityCheckLog checkLog = mock(IdentityCheckLog.class);
    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final IdentityHasher hasher = new IdentityHasher(new HashingProperties("unit-test-hash-secret"));
    private final IdentityCheckService service = new IdentityCheckService(
            registryClient,
            new IdentityCache(Caffeine.newBuilder().build(), hasher),
            hasher,
            checkLog,
            new IdentityCheckMetrics(meterRegistry),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void returnsMatchForValidDocument() {
        var record = record(DocumentStatus.VALID, LocalDate.of(2031, 3, 14));
        when(registryClient.findIdentity(any())).thenReturn(Optional.of(record));

        var result = service.check(QUERY, CLIENT_IP);

        assertThat(result.status()).isEqualTo(CheckStatus.MATCH);
        assertThat(result.record()).isEqualTo(record);
        assertThat(result.source()).isEqualTo(ResultSource.REGISTRY);
        assertThat(result.checkedAt()).isEqualTo(NOW);
    }

    @Test
    void returnsDocumentInvalidForExpiredDocument() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.EXPIRED, LocalDate.of(2024, 9, 17))));

        var result = service.check(QUERY, CLIENT_IP);

        assertThat(result.status()).isEqualTo(CheckStatus.DOCUMENT_INVALID);
    }

    @Test
    void returnsDocumentInvalidForLostDocument() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.LOST, LocalDate.of(2030, 4, 28))));

        var result = service.check(QUERY, CLIENT_IP);

        assertThat(result.status()).isEqualTo(CheckStatus.DOCUMENT_INVALID);
    }

    @Test
    void returnsDocumentInvalidWhenValidDocumentIsPastItsExpiryDate() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.VALID, LocalDate.of(2026, 6, 14))));

        var result = service.check(QUERY, CLIENT_IP);

        assertThat(result.status()).isEqualTo(CheckStatus.DOCUMENT_INVALID);
    }

    @Test
    void treatsDocumentExpiringTodayAsStillValid() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.VALID, LocalDate.of(2026, 6, 15))));

        var result = service.check(QUERY, CLIENT_IP);

        assertThat(result.status()).isEqualTo(CheckStatus.MATCH);
    }

    @Test
    void returnsNotFoundWithoutRecordWhenRegistryHasNoMatch() {
        when(registryClient.findIdentity(any())).thenReturn(Optional.empty());

        var result = service.check(QUERY, CLIENT_IP);

        assertThat(result.status()).isEqualTo(CheckStatus.NOT_FOUND);
        assertThat(result.record()).isNull();
    }

    @Test
    void sendsCheckIdAsRegistryRequestId() {
        when(registryClient.findIdentity(any())).thenReturn(Optional.empty());

        var result = service.check(QUERY, CLIENT_IP);

        var query = ArgumentCaptor.forClass(RegistryQuery.class);
        verify(registryClient).findIdentity(query.capture());
        assertThat(query.getValue().requestId()).isEqualTo(result.checkId());
        assertThat(query.getValue().personalNumber()).isEqualTo("8503141047");
        assertThat(query.getValue().documentNumber()).isEqualTo("645128730");
    }

    @Test
    void servesRepeatedMatchFromCacheWithoutCallingRegistry() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.VALID, LocalDate.of(2031, 3, 14))));
        var first = service.check(QUERY, CLIENT_IP);

        var second = service.check(QUERY, CLIENT_IP);

        assertThat(first.source()).isEqualTo(ResultSource.REGISTRY);
        assertThat(second.source()).isEqualTo(ResultSource.CACHE);
        assertThat(second.status()).isEqualTo(CheckStatus.MATCH);
        assertThat(second.checkId()).isNotEqualTo(first.checkId());
        verify(registryClient, times(1)).findIdentity(any());
    }

    @Test
    void doesNotCacheInvalidDocuments() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.LOST, LocalDate.of(2030, 4, 28))));
        service.check(QUERY, CLIENT_IP);

        var second = service.check(QUERY, CLIENT_IP);

        assertThat(second.source()).isEqualTo(ResultSource.REGISTRY);
        verify(registryClient, times(2)).findIdentity(any());
    }

    @Test
    void doesNotCacheNotFoundResults() {
        when(registryClient.findIdentity(any())).thenReturn(Optional.empty());
        service.check(QUERY, CLIENT_IP);

        var second = service.check(QUERY, CLIENT_IP);

        assertThat(second.source()).isEqualTo(ResultSource.REGISTRY);
        verify(registryClient, times(2)).findIdentity(any());
    }

    @Test
    void doesNotShareCacheEntriesBetweenDifferentDocuments() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.VALID, LocalDate.of(2031, 3, 14))));
        service.check(QUERY, CLIENT_IP);

        var other = service.check(new IdentityQuery(new PersonalNumber("8503141047"), "645128731"), CLIENT_IP);

        assertThat(other.source()).isEqualTo(ResultSource.REGISTRY);
    }

    @Test
    void logsCompletedCheckWithMaskedAndHashedIdentifiers() {
        when(registryClient.findIdentity(any())).thenReturn(Optional.empty());

        var result = service.check(QUERY, CLIENT_IP);

        var entry = loggedEntry();
        assertThat(entry.checkId()).isEqualTo(result.checkId());
        assertThat(entry.maskedPersonalNumber()).isEqualTo("******1047");
        assertThat(entry.documentNumberHash()).matches("[0-9a-f]{64}");
        assertThat(entry.outcome()).isEqualTo(new Completed(CheckStatus.NOT_FOUND, ResultSource.REGISTRY));
        assertThat(entry.clientIp()).isEqualTo(CLIENT_IP);
        assertThat(entry.checkedAt()).isEqualTo(NOW);
        assertThat(entry.latency()).isGreaterThanOrEqualTo(Duration.ZERO);
    }

    @Test
    void logsFailedCheckAndRethrowsRegistryFailure() {
        when(registryClient.findIdentity(any())).thenThrow(new RegistryException(RegistryFailure.TIMEOUT));

        assertThatThrownBy(() -> service.check(QUERY, CLIENT_IP))
                .isInstanceOfSatisfying(RegistryException.class,
                        e -> assertThat(e.failure()).isEqualTo(RegistryFailure.TIMEOUT));
        assertThat(loggedEntry().outcome()).isEqualTo(new Failed("REGISTRY_TIMEOUT"));
    }

    @Test
    void countsChecksByStatusSourceAndError() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.VALID, LocalDate.of(2031, 3, 14))))
                .thenThrow(new RegistryException(RegistryFailure.UNAVAILABLE));
        service.check(QUERY, CLIENT_IP);
        service.check(QUERY, CLIENT_IP);

        assertThatThrownBy(() -> service.check(new IdentityQuery(new PersonalNumber("8503141047"), "645128731"),
                CLIENT_IP)).isInstanceOf(RegistryException.class);

        assertThat(checkCount("MATCH", "REGISTRY", "none")).isEqualTo(1);
        assertThat(checkCount("MATCH", "CACHE", "none")).isEqualTo(1);
        assertThat(checkCount("FAILED", "REGISTRY", "REGISTRY_UNAVAILABLE")).isEqualTo(1);
    }

    private double checkCount(String status, String source, String error) {
        return meterRegistry.counter(IdentityCheckMetrics.CHECKS, "status", status, "source", source, "error", error)
                .count();
    }

    private CheckLogEntry loggedEntry() {
        var captor = ArgumentCaptor.forClass(CheckLogEntry.class);
        verify(checkLog).record(captor.capture());
        return captor.getValue();
    }

    private static RegistryRecord record(DocumentStatus status, LocalDate validUntil) {
        return new RegistryRecord(
                new Person("Ivan", "Petrov", "Testov", LocalDate.of(1985, 3, 14)),
                new Document(DocumentType.ID_CARD, status, validUntil));
    }
}
