package com.vdobrev.registrygateway.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.vdobrev.registrygateway.identity.CheckStatus;
import com.vdobrev.registrygateway.identity.IdentityCheckResult;
import com.vdobrev.registrygateway.identity.PersonalNumber;
import com.vdobrev.registrygateway.identity.ResultSource;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import com.vdobrev.registrygateway.registry.RegistryRecord.Document;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentStatus;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentType;
import com.vdobrev.registrygateway.registry.RegistryRecord.Person;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IdentityCheckResponseTest {

    private static final PersonalNumber PERSONAL_NUMBER = new PersonalNumber("8503141047");

    @Test
    void mapsPersonWithMaskedPersonalNumberAndDocument() {
        var record = new RegistryRecord(
                new Person("Ivan", "Petrov", "Testov", LocalDate.of(1985, 3, 14)),
                new Document(DocumentType.ID_CARD, DocumentStatus.VALID, LocalDate.of(2031, 3, 14)));
        var result = new IdentityCheckResult(UUID.randomUUID(), CheckStatus.MATCH, PERSONAL_NUMBER, record,
                ResultSource.CACHE, Instant.parse("2026-06-15T10:00:00Z"));

        var response = IdentityCheckResponse.from(result);

        assertThat(response.checkId()).isEqualTo(result.checkId());
        assertThat(response.status()).isEqualTo(CheckStatus.MATCH);
        assertThat(response.source()).isEqualTo(ResultSource.CACHE);
        assertThat(response.person().personalNumber()).isEqualTo("******1047");
        assertThat(response.person().firstName()).isEqualTo("Ivan");
        assertThat(response.person().birthDate()).isEqualTo(LocalDate.of(1985, 3, 14));
        assertThat(response.document().type()).isEqualTo(DocumentType.ID_CARD);
        assertThat(response.document().validUntil()).isEqualTo(LocalDate.of(2031, 3, 14));
    }

    @Test
    void leavesPersonAndDocumentEmptyWhenNotFound() {
        var result = new IdentityCheckResult(UUID.randomUUID(), CheckStatus.NOT_FOUND, PERSONAL_NUMBER, null,
                ResultSource.REGISTRY, Instant.parse("2026-06-15T10:00:00Z"));

        var response = IdentityCheckResponse.from(result);

        assertThat(response.person()).isNull();
        assertThat(response.document()).isNull();
    }
}
