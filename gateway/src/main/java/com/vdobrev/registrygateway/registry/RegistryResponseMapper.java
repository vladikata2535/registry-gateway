package com.vdobrev.registrygateway.registry;

import com.vdobrev.registrygateway.registry.RegistryRecord.Document;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentStatus;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentType;
import com.vdobrev.registrygateway.registry.RegistryRecord.Person;
import com.vdobrev.registrygateway.registry.soap.GetPersonIdentityRequest;
import com.vdobrev.registrygateway.registry.soap.GetPersonIdentityResponse;
import java.time.LocalDate;
import java.util.Optional;
import javax.xml.datatype.XMLGregorianCalendar;

final class RegistryResponseMapper {

    private RegistryResponseMapper() {
    }

    static GetPersonIdentityRequest toRequest(RegistryQuery query) {
        var request = new GetPersonIdentityRequest();
        request.setPersonalNumber(query.personalNumber());
        request.setDocumentNumber(query.documentNumber());
        request.setRequestId(query.requestId().toString());
        return request;
    }

    static Optional<RegistryRecord> toRecord(GetPersonIdentityResponse response) {
        return switch (response.getDocumentStatus()) {
            case NOT_FOUND -> Optional.empty();
            case VALID -> Optional.of(toRecord(response, DocumentStatus.VALID));
            case EXPIRED -> Optional.of(toRecord(response, DocumentStatus.EXPIRED));
            case LOST -> Optional.of(toRecord(response, DocumentStatus.LOST));
        };
    }

    private static RegistryRecord toRecord(GetPersonIdentityResponse response, DocumentStatus status) {
        var person = new Person(
                response.getFirstName(),
                response.getMiddleName(),
                response.getLastName(),
                toLocalDate(response.getBirthDate()));
        var document = new Document(
                toDocumentType(response.getDocumentType()),
                status,
                toLocalDate(response.getDocumentValidUntil()));
        return new RegistryRecord(person, document);
    }

    private static DocumentType toDocumentType(com.vdobrev.registrygateway.registry.soap.DocumentType type) {
        return switch (type) {
            case ID_CARD -> DocumentType.ID_CARD;
            case PASSPORT -> DocumentType.PASSPORT;
        };
    }

    private static LocalDate toLocalDate(XMLGregorianCalendar calendar) {
        return LocalDate.of(calendar.getYear(), calendar.getMonth(), calendar.getDay());
    }
}
