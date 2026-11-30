package com.vdobrev.registrygateway;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.vdobrev.registrygateway.registry.RegistryRecord;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureObservability(tracing = false)
@Testcontainers(disabledWithoutDocker = true)
public abstract class IntegrationTest {

    protected static final String API_KEY = "integration-test-key";
    protected static final String CHECKS_PATH = "/api/v1/identity-checks";

    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    protected static final WireMockServer REGISTRY = new WireMockServer(wireMockConfig().dynamicPort());

    @Autowired
    protected TestRestTemplate restTemplate;

    @Autowired
    private Cache<String, RegistryRecord> identityRecordCache;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @DynamicPropertySource
    static void connectInfrastructure(DynamicPropertyRegistry properties) {
        POSTGRES.start();
        if (!REGISTRY.isRunning()) {
            REGISTRY.start();
        }
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
        properties.add("registry.endpoint", () -> REGISTRY.baseUrl() + RegistryStubs.REGISTRY_PATH);
    }

    @BeforeEach
    void resetRegistryState() {
        REGISTRY.resetAll();
        identityRecordCache.invalidateAll();
        circuitBreakerRegistry.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    protected ResponseEntity<JsonNode> postCheck(String personalNumber, String documentNumber) {
        return postCheck(personalNumber, documentNumber, authenticatedHeaders());
    }

    protected ResponseEntity<JsonNode> postCheck(String personalNumber, String documentNumber, HttpHeaders headers) {
        var body = Map.of("personalNumber", personalNumber, "documentNumber", documentNumber);
        return restTemplate.exchange(CHECKS_PATH, HttpMethod.POST, new HttpEntity<>(body, headers), JsonNode.class);
    }

    protected ResponseEntity<JsonNode> get(String path, Object... uriVariables) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authenticatedHeaders()), JsonNode.class,
                uriVariables);
    }

    protected static HttpHeaders authenticatedHeaders() {
        var headers = new HttpHeaders();
        headers.set("X-Api-Key", API_KEY);
        return headers;
    }
}
