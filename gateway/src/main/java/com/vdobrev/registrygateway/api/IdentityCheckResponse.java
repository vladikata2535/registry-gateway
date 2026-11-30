package com.vdobrev.registrygateway.api;

import com.vdobrev.registrygateway.identity.CheckStatus;
import com.vdobrev.registrygateway.identity.IdentityCheckResult;
import com.vdobrev.registrygateway.identity.ResultSource;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentStatus;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

record IdentityCheckResponse(
        UUID checkId,
        CheckStatus status,
        PersonView person,
        DocumentView document,
        ResultSource source,
        Instant checkedAt) {

    static IdentityCheckResponse from(IdentityCheckResult result) {
        var record = result.record();
        var maskedPersonalNumber = result.personalNumber().masked();
        return new IdentityCheckResponse(
                result.checkId(),
                result.status(),
                record == null ? null : PersonView.from(record.person(), maskedPersonalNumber),
                record == null ? null : DocumentView.from(record.document()),
                result.source(),
                result.checkedAt());
    }

    record PersonView(
            String personalNumber,
            String firstName,
            String middleName,
            String lastName,
            LocalDate birthDate) {

        static PersonView from(RegistryRecord.Person person, String maskedPersonalNumber) {
            return new PersonView(
                    maskedPersonalNumber,
                    person.firstName(),
                    person.middleName(),
                    person.lastName(),
                    person.birthDate());
        }
    }

    record DocumentView(DocumentType type, DocumentStatus status, LocalDate validUntil) {

        static DocumentView from(RegistryRecord.Document document) {
            return new DocumentView(document.type(), document.status(), document.validUntil());
        }
    }
}
