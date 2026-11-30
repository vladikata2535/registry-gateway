package com.vdobrev.registrygateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

class ApiKeyIT extends IntegrationTest {

    @Test
    void rejectsRequestWithoutApiKey() {
        var response = postCheck("8503141047", "645128730", new HttpHeaders());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody().path("errorCode").asText()).isEqualTo("UNAUTHORIZED");
    }

    @Test
    void rejectsRequestWithUnknownApiKey() {
        var headers = new HttpHeaders();
        headers.set("X-Api-Key", "not-a-real-key");

        var response = postCheck("8503141047", "645128730", headers);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void exposesHealthProbesWithoutApiKey() {
        var response = restTemplate.getForEntity("/actuator/health/liveness", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void servesApiDocumentationWithoutApiKey() {
        var docs = restTemplate.getForEntity("/v3/api-docs", String.class);
        var ui = restTemplate.getForEntity("/swagger-ui/index.html", String.class);

        assertThat(docs.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ui.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void protectsPrometheusEndpoint() {
        var anonymous = restTemplate.getForEntity("/actuator/prometheus", String.class);
        var authenticated = restTemplate.exchange("/actuator/prometheus", HttpMethod.GET,
                new HttpEntity<>(authenticatedHeaders()), String.class);

        assertThat(anonymous.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(authenticated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(authenticated.getBody()).contains("audit_write_failures_total", "resilience4j_circuitbreaker_state");
    }
}
