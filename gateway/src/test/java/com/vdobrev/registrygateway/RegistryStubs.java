package com.vdobrev.registrygateway;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;

import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;

public final class RegistryStubs {

    public static final String REGISTRY_PATH = "/ws";

    private RegistryStubs() {
    }

    public static MappingBuilder registryAnswers(ResponseDefinitionBuilder response) {
        return post(urlEqualTo(REGISTRY_PATH)).willReturn(response);
    }

    public static ResponseDefinitionBuilder validIdCard() {
        return person("VALID", "2031-03-14");
    }

    public static ResponseDefinitionBuilder expiredIdCard() {
        return person("EXPIRED", "2024-09-17");
    }

    public static ResponseDefinitionBuilder notFound() {
        return soap(200, """
                <r:GetPersonIdentityResponse xmlns:r="urn:registry:person-identity:v1">
                    <r:documentStatus>NOT_FOUND</r:documentStatus>
                </r:GetPersonIdentityResponse>
                """);
    }

    public static ResponseDefinitionBuilder serverFault() {
        return fault("soap:Server", "Registry temporarily unavailable");
    }

    public static ResponseDefinitionBuilder clientFault() {
        return fault("soap:Client", "Validation error");
    }

    private static ResponseDefinitionBuilder person(String status, String validUntil) {
        return soap(200, """
                <r:GetPersonIdentityResponse xmlns:r="urn:registry:person-identity:v1">
                    <r:firstName>Ivan</r:firstName>
                    <r:middleName>Petrov</r:middleName>
                    <r:lastName>Testov</r:lastName>
                    <r:birthDate>1985-03-14</r:birthDate>
                    <r:documentType>ID_CARD</r:documentType>
                    <r:documentValidUntil>%s</r:documentValidUntil>
                    <r:documentStatus>%s</r:documentStatus>
                </r:GetPersonIdentityResponse>
                """.formatted(validUntil, status));
    }

    private static ResponseDefinitionBuilder fault(String code, String message) {
        return soap(500, """
                <soap:Fault>
                    <faultcode>%s</faultcode>
                    <faultstring>%s</faultstring>
                </soap:Fault>
                """.formatted(code, message));
    }

    private static ResponseDefinitionBuilder soap(int status, String body) {
        return aResponse()
                .withStatus(status)
                .withHeader("Content-Type", "text/xml; charset=utf-8")
                .withBody("""
                        <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                            <soap:Body>%s</soap:Body>
                        </soap:Envelope>
                        """.formatted(body));
    }
}
