package com.vdobrev.registrygateway;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.vdobrev.registrygateway.RegistryStubs.REGISTRY_PATH;
import static com.vdobrev.registrygateway.RegistryStubs.clientFault;
import static com.vdobrev.registrygateway.RegistryStubs.registryAnswers;
import static com.vdobrev.registrygateway.RegistryStubs.serverFault;
import static com.vdobrev.registrygateway.RegistryStubs.validIdCard;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class RegistryFailureIT extends IntegrationTest {

    private static final String PERSONAL_NUMBER = "8503141047";
    private static final String DOCUMENT_NUMBER = "645128730";

    @Test
    void returnsServiceUnavailableAfterRetryingSoapServerFault() {
        REGISTRY.stubFor(registryAnswers(serverFault()));

        var response = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getHeaders().getContentType()).hasToString("application/problem+json");
        assertThat(response.getBody().path("errorCode").asText()).isEqualTo("REGISTRY_UNAVAILABLE");
        REGISTRY.verify(3, postRequestedFor(urlEqualTo(REGISTRY_PATH)));
    }

    @Test
    void returnsServiceUnavailableWhenRegistryAnswersWithHttpError() {
        REGISTRY.stubFor(registryAnswers(aResponse().withStatus(503)));

        var response = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody().path("errorCode").asText()).isEqualTo("REGISTRY_UNAVAILABLE");
    }

    @Test
    void returnsBadGatewayWithoutRetryingWhenRegistryRejectsRequest() {
        REGISTRY.stubFor(registryAnswers(clientFault()));

        var response = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(response.getBody().path("errorCode").asText()).isEqualTo("REGISTRY_REQUEST_REJECTED");
        REGISTRY.verify(1, postRequestedFor(urlEqualTo(REGISTRY_PATH)));
    }

    @Test
    void returnsGatewayTimeoutWhenRegistryIsTooSlow() {
        REGISTRY.stubFor(registryAnswers(validIdCard().withFixedDelay(1_500)));

        var response = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
        assertThat(response.getBody().path("errorCode").asText()).isEqualTo("REGISTRY_TIMEOUT");
        REGISTRY.verify(3, postRequestedFor(urlEqualTo(REGISTRY_PATH)));
    }

    @Test
    void returnsServiceUnavailableWhenCircuitIsOpen() {
        REGISTRY.stubFor(registryAnswers(serverFault()));
        postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);
        postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);
        var registryCallsBeforeOpenCircuit = REGISTRY.countRequestsMatching(
                postRequestedFor(urlEqualTo(REGISTRY_PATH)).build()).getCount();

        var response = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody().path("errorCode").asText()).isEqualTo("REGISTRY_CIRCUIT_OPEN");
        REGISTRY.verify(registryCallsBeforeOpenCircuit, postRequestedFor(urlEqualTo(REGISTRY_PATH)));
    }

    @Test
    void auditsFailedCheckWithErrorCode() {
        REGISTRY.stubFor(registryAnswers(serverFault()));
        postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        var history = get(CHECKS_PATH + "?status=FAILED&size=1");

        var latest = history.getBody().path("items").get(0);
        assertThat(latest.path("status").asText()).isEqualTo("FAILED");
        assertThat(latest.path("errorCode").asText()).isEqualTo("REGISTRY_UNAVAILABLE");
        assertThat(latest.path("personalNumber").asText()).isEqualTo("******1047");
    }
}
