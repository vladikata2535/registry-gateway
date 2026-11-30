package com.vdobrev.mockregistry.ws;

import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.clientOrSenderFault;
import static org.springframework.ws.test.server.ResponseMatchers.noFault;
import static org.springframework.ws.test.server.ResponseMatchers.xpath;

import java.util.Map;
import javax.xml.transform.Source;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.ws.test.server.MockWebServiceClient;
import org.springframework.xml.transform.StringSource;

@SpringBootTest(properties = {
        "registry.chaos.min-latency=0ms",
        "registry.chaos.max-latency=0ms",
        "registry.chaos.fault-rate=0"
})
class PersonIdentityEndpointTest {

    private static final Map<String, String> NAMESPACES = Map.of("r", WebServiceConfig.NAMESPACE);

    @Autowired
    private ApplicationContext applicationContext;

    private MockWebServiceClient client;

    @BeforeEach
    void setUp() {
        client = MockWebServiceClient.createClient(applicationContext);
    }

    @Test
    void returnsPersonAndDocumentForKnownIdentity() {
        client.sendRequest(withPayload(request("8503141047", "645128730")))
                .andExpect(noFault())
                .andExpect(xpath("//r:firstName", NAMESPACES).evaluatesTo("Ivan"))
                .andExpect(xpath("//r:lastName", NAMESPACES).evaluatesTo("Testov"))
                .andExpect(xpath("//r:birthDate", NAMESPACES).evaluatesTo("1985-03-14"))
                .andExpect(xpath("//r:documentType", NAMESPACES).evaluatesTo("ID_CARD"))
                .andExpect(xpath("//r:documentStatus", NAMESPACES).evaluatesTo("VALID"));
    }

    @Test
    void returnsExpiredStatusForExpiredDocument() {
        client.sendRequest(withPayload(request("9509176335", "612874539")))
                .andExpect(noFault())
                .andExpect(xpath("//r:documentStatus", NAMESPACES).evaluatesTo("EXPIRED"));
    }

    @Test
    void returnsNotFoundWithoutPersonDataForUnknownIdentity() {
        client.sendRequest(withPayload(request("8208193865", "600000001")))
                .andExpect(noFault())
                .andExpect(xpath("//r:documentStatus", NAMESPACES).evaluatesTo("NOT_FOUND"))
                .andExpect(xpath("//r:firstName", NAMESPACES).doesNotExist());
    }

    @Test
    void returnsClientFaultForMalformedPersonalNumber() {
        client.sendRequest(withPayload(request("85031410", "645128730")))
                .andExpect(clientOrSenderFault());
    }

    private static Source request(String personalNumber, String documentNumber) {
        return new StringSource("""
                <r:GetPersonIdentityRequest xmlns:r="urn:registry:person-identity:v1">
                    <r:personalNumber>%s</r:personalNumber>
                    <r:documentNumber>%s</r:documentNumber>
                    <r:requestId>3f1c2a4e-8b7d-4c1e-9a6f-2d5b8e7c1a90</r:requestId>
                </r:GetPersonIdentityRequest>
                """.formatted(personalNumber, documentNumber));
    }
}
