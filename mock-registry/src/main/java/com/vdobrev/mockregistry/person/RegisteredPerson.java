package com.vdobrev.mockregistry.person;

import com.vdobrev.mockregistry.contract.DocumentStatus;
import com.vdobrev.mockregistry.contract.DocumentType;
import java.time.LocalDate;

public record RegisteredPerson(
        String personalNumber,
        String documentNumber,
        String firstName,
        String middleName,
        String lastName,
        LocalDate birthDate,
        DocumentType documentType,
        LocalDate documentValidUntil,
        DocumentStatus documentStatus) {
}
