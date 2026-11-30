package com.vdobrev.registrygateway.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.vdobrev.registrygateway.registry.RegistryClient;
import com.vdobrev.registrygateway.registry.RegistryException;
import com.vdobrev.registrygateway.registry.RegistryFailure;
import com.vdobrev.registrygateway.registry.RegistryQuery;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import com.vdobrev.registrygateway.registry.RegistryRecord.Document;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentStatus;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentType;
import com.vdobrev.registrygateway.registry.RegistryRecord.Person;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class IdentityCheckServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-15T10:00:00Z");
    private static final IdentityQuery QUERY = new IdentityQuery(new PersonalNumber("8503141047"), "645128730");

    private final RegistryClient registryClient = mock(RegistryClient.class);
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final IdentityCache cache = new IdentityCache(
            Caffeine.newBuilder().build(),
            new IdentityHasher(new HashingProperties("unit-test-hash-secret")));
    private final IdentityCheckService service = new IdentityCheckService(registryClient, cache, clock);

    @Test
    void returnsMatchForValidDocument() {
        var record = record(DocumentStatus.VALID, LocalDate.of(2031, 3, 14));
        when(registryClient.findIdentity(any())).thenReturn(Optional.of(record));

        var result = service.check(QUERY);

        assertThat(result.status()).isEqualTo(CheckStatus.MATCH);
        assertThat(result.record()).isEqualTo(record);
        assertThat(result.source()).isEqualTo(ResultSource.REGISTRY);
        assertThat(result.checkedAt()).isEqualTo(NOW);
    }

    @Test
    void returnsDocumentInvalidForExpiredDocument() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.EXPIRED, LocalDate.of(2024, 9, 17))));

        var result = service.check(QUERY);

        assertThat(result.status()).isEqualTo(CheckStatus.DOCUMENT_INVALID);
    }

    @Test
    void returnsDocumentInvalidForLostDocument() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.LOST, LocalDate.of(2030, 4, 28))));

        var result = service.check(QUERY);

        assertThat(result.status()).isEqualTo(CheckStatus.DOCUMENT_INVALID);
    }

    @Test
    void returnsDocumentInvalidWhenValidDocumentIsPastItsExpiryDate() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.VALID, LocalDate.of(2026, 6, 14))));

        var result = service.check(QUERY);

        assertThat(result.status()).isEqualTo(CheckStatus.DOCUMENT_INVALID);
    }

    @Test
    void treatsDocumentExpiringTodayAsStillValid() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.VALID, LocalDate.of(2026, 6, 15))));

        var result = service.check(QUERY);

        assertThat(result.status()).isEqualTo(CheckStatus.MATCH);
    }

    @Test
    void returnsNotFoundWithoutRecordWhenRegistryHasNoMatch() {
        when(registryClient.findIdentity(any())).thenReturn(Optional.empty());

        var result = service.check(QUERY);

        assertThat(result.status()).isEqualTo(CheckStatus.NOT_FOUND);
        assertThat(result.record()).isNull();
    }

    @Test
    void sendsCheckIdAsRegistryRequestId() {
        when(registryClient.findIdentity(any())).thenReturn(Optional.empty());

        var result = service.check(QUERY);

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
        var first = service.check(QUERY);

        var second = service.check(QUERY);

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
        service.check(QUERY);

        var second = service.check(QUERY);

        assertThat(second.source()).isEqualTo(ResultSource.REGISTRY);
        verify(registryClient, times(2)).findIdentity(any());
    }

    @Test
    void doesNotCacheNotFoundResults() {
        when(registryClient.findIdentity(any())).thenReturn(Optional.empty());
        service.check(QUERY);

        var second = service.check(QUERY);

        assertThat(second.source()).isEqualTo(ResultSource.REGISTRY);
        verify(registryClient, times(2)).findIdentity(any());
    }

    @Test
    void doesNotShareCacheEntriesBetweenDifferentDocuments() {
        when(registryClient.findIdentity(any()))
                .thenReturn(Optional.of(record(DocumentStatus.VALID, LocalDate.of(2031, 3, 14))));
        service.check(QUERY);

        var other = service.check(new IdentityQuery(new PersonalNumber("8503141047"), "645128731"));

        assertThat(other.source()).isEqualTo(ResultSource.REGISTRY);
    }

    @Test
    void propagatesRegistryFailures() {
        when(registryClient.findIdentity(any())).thenThrow(new RegistryException(RegistryFailure.TIMEOUT));

        assertThatThrownBy(() -> service.check(QUERY))
                .isInstanceOfSatisfying(RegistryException.class,
                        e -> assertThat(e.failure()).isEqualTo(RegistryFailure.TIMEOUT));
    }

    private static RegistryRecord record(DocumentStatus status, LocalDate validUntil) {
        return new RegistryRecord(
                new Person("Ivan", "Petrov", "Testov", LocalDate.of(1985, 3, 14)),
                new Document(DocumentType.ID_CARD, status, validUntil));
    }
}
