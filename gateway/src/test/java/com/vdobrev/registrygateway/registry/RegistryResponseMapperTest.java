package com.vdobrev.registrygateway.registry;

import static org.assertj.core.api.Assertions.assertThat;

import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentStatus;
import com.vdobrev.registrygateway.registry.RegistryRecord.DocumentType;
import com.vdobrev.registrygateway.registry.soap.GetPersonIdentityResponse;
import java.time.LocalDate;
import java.util.UUID;
import javax.xml.datatype.DatatypeFactory;
import org.junit.jupiter.api.Test;

class RegistryResponseMapperTest {

    @Test
    void mapsQueryToSoapRequest() {
        var requestId = UUID.randomUUID();

        var request = RegistryResponseMapper.toRequest(new RegistryQuery(requestId, "8503141047", "645128730"));

        assertThat(request.getPersonalNumber()).isEqualTo("8503141047");
        assertThat(request.getDocumentNumber()).isEqualTo("645128730");
        assertThat(request.getRequestId()).isEqualTo(requestId.toString());
    }

    @Test
    void mapsFoundPersonWithValidDocument() {
        var response = response(com.vdobrev.registrygateway.registry.soap.DocumentStatus.VALID);

        var record = RegistryResponseMapper.toRecord(response);

        assertThat(record).hasValueSatisfying(found -> {
            assertThat(found.person().firstName()).isEqualTo("Ivan");
            assertThat(found.person().middleName()).isEqualTo("Petrov");
            assertThat(found.person().lastName()).isEqualTo("Testov");
            assertThat(found.person().birthDate()).isEqualTo(LocalDate.of(1985, 3, 14));
            assertThat(found.document().type()).isEqualTo(DocumentType.ID_CARD);
            assertThat(found.document().status()).isEqualTo(DocumentStatus.VALID);
            assertThat(found.document().validUntil()).isEqualTo(LocalDate.of(2031, 3, 14));
        });
    }

    @Test
    void mapsExpiredAndLostDocumentStatuses() {
        var expired = RegistryResponseMapper.toRecord(
                response(com.vdobrev.registrygateway.registry.soap.DocumentStatus.EXPIRED));
        var lost = RegistryResponseMapper.toRecord(
                response(com.vdobrev.registrygateway.registry.soap.DocumentStatus.LOST));

        assertThat(expired).map(found -> found.document().status()).contains(DocumentStatus.EXPIRED);
        assertThat(lost).map(found -> found.document().status()).contains(DocumentStatus.LOST);
    }

    @Test
    void mapsMissingMiddleNameToNull() {
        var response = response(com.vdobrev.registrygateway.registry.soap.DocumentStatus.VALID);
        response.setMiddleName(null);

        var record = RegistryResponseMapper.toRecord(response);

        assertThat(record).map(found -> found.person().middleName()).isEmpty();
    }

    @Test
    void returnsEmptyWhenRegistryReportsNotFound() {
        var response = new GetPersonIdentityResponse();
        response.setDocumentStatus(com.vdobrev.registrygateway.registry.soap.DocumentStatus.NOT_FOUND);

        var record = RegistryResponseMapper.toRecord(response);

        assertThat(record).isEmpty();
    }

    private static GetPersonIdentityResponse response(com.vdobrev.registrygateway.registry.soap.DocumentStatus status) {
        var dates = DatatypeFactory.newDefaultInstance();
        var response = new GetPersonIdentityResponse();
        response.setFirstName("Ivan");
        response.setMiddleName("Petrov");
        response.setLastName("Testov");
        response.setBirthDate(dates.newXMLGregorianCalendar("1985-03-14"));
        response.setDocumentType(com.vdobrev.registrygateway.registry.soap.DocumentType.ID_CARD);
        response.setDocumentValidUntil(dates.newXMLGregorianCalendar("2031-03-14"));
        response.setDocumentStatus(status);
        return response;
    }
}
