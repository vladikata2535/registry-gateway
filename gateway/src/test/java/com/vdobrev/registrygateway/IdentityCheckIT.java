package com.vdobrev.registrygateway;

import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.vdobrev.registrygateway.RegistryStubs.REGISTRY_PATH;
import static com.vdobrev.registrygateway.RegistryStubs.expiredIdCard;
import static com.vdobrev.registrygateway.RegistryStubs.notFound;
import static com.vdobrev.registrygateway.RegistryStubs.registryAnswers;
import static com.vdobrev.registrygateway.RegistryStubs.validIdCard;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

class IdentityCheckIT extends IntegrationTest {

    private static final String PERSONAL_NUMBER = "8503141047";
    private static final String DOCUMENT_NUMBER = "645128730";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void returnsMatchWithMaskedPersonalNumberForValidDocument() {
        REGISTRY.stubFor(registryAnswers(validIdCard()));

        var response = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = response.getBody();
        assertThat(body.path("status").asText()).isEqualTo("MATCH");
        assertThat(body.path("source").asText()).isEqualTo("REGISTRY");
        assertThat(body.path("person").path("personalNumber").asText()).isEqualTo("******1047");
        assertThat(body.path("person").path("firstName").asText()).isEqualTo("Ivan");
        assertThat(body.path("document").path("status").asText()).isEqualTo("VALID");
        assertThat(body.toString()).doesNotContain(PERSONAL_NUMBER);
    }

    @Test
    void returnsNotFoundWithoutPersonWhenRegistryHasNoRecord() {
        REGISTRY.stubFor(registryAnswers(notFound()));

        var response = postCheck("8208193865", "600000001");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("status").asText()).isEqualTo("NOT_FOUND");
        assertThat(response.getBody().path("person").isNull()).isTrue();
        assertThat(response.getBody().path("document").isNull()).isTrue();
    }

    @Test
    void returnsDocumentInvalidForExpiredDocument() {
        REGISTRY.stubFor(registryAnswers(expiredIdCard()));

        var response = postCheck("9509176335", "612874539");

        assertThat(response.getBody().path("status").asText()).isEqualTo("DOCUMENT_INVALID");
        assertThat(response.getBody().path("document").path("status").asText()).isEqualTo("EXPIRED");
    }

    @Test
    void servesSecondIdenticalRequestFromCache() {
        REGISTRY.stubFor(registryAnswers(validIdCard()));
        postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        var second = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER);

        assertThat(second.getBody().path("source").asText()).isEqualTo("CACHE");
        assertThat(second.getBody().path("status").asText()).isEqualTo("MATCH");
        REGISTRY.verify(1, postRequestedFor(urlEqualTo(REGISTRY_PATH)));
    }

    @Test
    void writesAuditRowWithoutRawIdentifiers() {
        REGISTRY.stubFor(registryAnswers(validIdCard()));

        var checkId = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER).getBody().path("checkId").asText();

        var row = jdbcTemplate.queryForMap("select * from identity_check where id = ?", UUID.fromString(checkId));
        assertThat(row.get("masked_personal_number")).isEqualTo("******1047");
        assertThat(row.get("document_number_hash").toString()).hasSize(64).doesNotContain(DOCUMENT_NUMBER);
        assertThat(row.get("status")).isEqualTo("MATCH");
        assertThat(row.get("source")).isEqualTo("REGISTRY");
        assertThat(row.get("error_code")).isNull();
        assertThat(row.get("client_ip")).isNotNull();
        assertThat(row.get("created_at")).isNotNull();
    }

    @Test
    void returnsStoredCheckById() {
        REGISTRY.stubFor(registryAnswers(validIdCard()));
        var checkId = postCheck(PERSONAL_NUMBER, DOCUMENT_NUMBER).getBody().path("checkId").asText();

        var response = get(CHECKS_PATH + "/{checkId}", checkId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().path("checkId").asText()).isEqualTo(checkId);
        assertThat(response.getBody().path("status").asText()).isEqualTo("MATCH");
        assertThat(response.getBody().path("personalNumber").asText()).isEqualTo("******1047");
    }

    @Test
    void returnsNotFoundProblemForUnknownCheckId() {
        var response = get(CHECKS_PATH + "/{checkId}", UUID.randomUUID());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().path("errorCode").asText()).isEqualTo("CHECK_NOT_FOUND");
    }

    @Test
    void listsHistoryFilteredByStatus() {
        REGISTRY.stubFor(registryAnswers(notFound()));
        var checkId = postCheck("8208193865", "600000001").getBody().path("checkId").asText();

        var response = get(CHECKS_PATH + "?status=NOT_FOUND&size=100");

        var items = response.getBody().path("items");
        assertThat(items.findValuesAsText("checkId")).contains(checkId);
        assertThat(items.findValuesAsText("status")).containsOnly("NOT_FOUND");
    }

    @Test
    void propagatesRequestIdAndCheckIdToRegistry() {
        REGISTRY.stubFor(registryAnswers(notFound()));
        var headers = authenticatedHeaders();
        headers.set("X-Request-Id", "it-trace-001");

        var response = postCheck("8208193865", "600000001", headers);

        var checkId = response.getBody().path("checkId").asText();
        assertThat(response.getHeaders().getFirst("X-Request-Id")).isEqualTo("it-trace-001");
        REGISTRY.verify(postRequestedFor(urlEqualTo(REGISTRY_PATH))
                .withHeader("X-Request-Id", equalTo("it-trace-001"))
                .withRequestBody(containing(checkId)));
    }

    @Test
    void rejectsInvalidPersonalNumberWithoutCallingRegistry() {
        var response = postCheck("8503141048", DOCUMENT_NUMBER);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().path("errorCode").asText()).isEqualTo("VALIDATION_FAILED");
        REGISTRY.verify(0, postRequestedFor(urlEqualTo(REGISTRY_PATH)));
    }
}
