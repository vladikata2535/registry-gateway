package com.vdobrev.mockregistry.ws;

import com.vdobrev.mockregistry.contract.DocumentStatus;
import com.vdobrev.mockregistry.contract.GetPersonIdentityResponse;
import com.vdobrev.mockregistry.person.RegisteredPerson;
import java.time.LocalDate;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;

final class PersonIdentityResponses {

    private PersonIdentityResponses() {
    }

    static GetPersonIdentityResponse found(RegisteredPerson person) {
        var response = new GetPersonIdentityResponse();
        response.setFirstName(person.firstName());
        response.setMiddleName(person.middleName());
        response.setLastName(person.lastName());
        response.setBirthDate(toXmlDate(person.birthDate()));
        response.setDocumentType(person.documentType());
        response.setDocumentValidUntil(toXmlDate(person.documentValidUntil()));
        response.setDocumentStatus(person.documentStatus());
        return response;
    }

    static GetPersonIdentityResponse notFound() {
        var response = new GetPersonIdentityResponse();
        response.setDocumentStatus(DocumentStatus.NOT_FOUND);
        return response;
    }

    private static XMLGregorianCalendar toXmlDate(LocalDate date) {
        return DatatypeFactory.newDefaultInstance().newXMLGregorianCalendar(date.toString());
    }
}
