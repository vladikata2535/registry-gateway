package com.vdobrev.registrygateway.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vdobrev.registrygateway.audit.AuditEntry;
import com.vdobrev.registrygateway.audit.AuditSearch;
import com.vdobrev.registrygateway.audit.AuditService;
import com.vdobrev.registrygateway.audit.AuditStatus;
import com.vdobrev.registrygateway.identity.CheckLogEntry;
import com.vdobrev.registrygateway.identity.CheckOutcome;
import com.vdobrev.registrygateway.identity.IdentityCheckService;
import com.vdobrev.registrygateway.registry.RegistryException;
import com.vdobrev.registrygateway.registry.RegistryFailure;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(IdentityCheckController.class)
@AutoConfigureMockMvc(addFilters = false)
class IdentityCheckControllerTest {

    private static final String VALID_BODY = """
            {"personalNumber": "8503141047", "documentNumber": "645128730"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IdentityCheckService identityCheckService;

    @MockitoBean
    private AuditService auditService;

    @Test
    void returnsStoredCheckById() throws Exception {
        var entry = storedEntry();
        when(auditService.find(entry.getId())).thenReturn(Optional.of(entry));

        mockMvc.perform(get("/api/v1/identity-checks/{checkId}", entry.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.checkId").value(entry.getId().toString()))
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("REGISTRY_TIMEOUT"))
                .andExpect(jsonPath("$.personalNumber").value("******1047"));
    }

    @Test
    void returnsNotFoundProblemForUnknownCheck() throws Exception {
        when(auditService.find(any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/identity-checks/{checkId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("CHECK_NOT_FOUND"));
    }

    @Test
    void returnsMalformedRequestProblemForInvalidCheckId() throws Exception {
        mockMvc.perform(get("/api/v1/identity-checks/{checkId}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("MALFORMED_REQUEST"));
    }

    @Test
    void returnsPagedHistoryFilteredByStatus() throws Exception {
        var entry = storedEntry();
        when(auditService.search(any(), any())).thenReturn(new PageImpl<>(List.of(entry), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/api/v1/identity-checks")
                        .param("status", "FAILED")
                        .param("from", "2026-06-01T00:00:00Z")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].checkId").value(entry.getId().toString()))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.size").value(5));

        var search = ArgumentCaptor.forClass(AuditSearch.class);
        var pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(auditService).search(search.capture(), pageable.capture());
        assertThat(search.getValue().status()).isEqualTo(AuditStatus.FAILED);
        assertThat(search.getValue().from()).isEqualTo(Instant.parse("2026-06-01T00:00:00Z"));
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
    }

    @Test
    void rejectsPageSizeAboveLimit() throws Exception {
        mockMvc.perform(get("/api/v1/identity-checks").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.violations[0].field").value("size"));
    }

    @Test
    void rejectsUnknownStatusFilter() throws Exception {
        mockMvc.perform(get("/api/v1/identity-checks").param("status", "MAYBE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("MALFORMED_REQUEST"));
    }

    private static AuditEntry storedEntry() {
        return AuditEntry.from(new CheckLogEntry(UUID.randomUUID(), "******1047", "a1b2c3",
                new CheckOutcome.Failed("REGISTRY_TIMEOUT"), Duration.ofMillis(6600), "10.0.0.7",
                Instant.parse("2026-06-15T10:00:00Z")));
    }

    @Test
    void returnsValidationProblemForInvalidPersonalNumber() throws Exception {
        var response = postCheck("""
                {"personalNumber": "8503141048", "documentNumber": "645128730"}
                """);

        response.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.violations[0].field").value("personalNumber"));
    }

    @Test
    void returnsValidationProblemForMalformedDocumentNumber() throws Exception {
        var response = postCheck("""
                {"personalNumber": "8503141047", "documentNumber": "ab-12"}
                """);

        response.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.violations[0].field").value("documentNumber"));
    }

    @Test
    void returnsMalformedRequestProblemForUnreadableBody() throws Exception {
        var response = postCheck("{not json");

        response.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("MALFORMED_REQUEST"));
    }

    @Test
    void returnsGatewayTimeoutWhenRegistryTimesOut() throws Exception {
        when(identityCheckService.check(any(), any())).thenThrow(new RegistryException(RegistryFailure.TIMEOUT));

        postCheck(VALID_BODY)
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.errorCode").value("REGISTRY_TIMEOUT"));
    }

    @Test
    void returnsServiceUnavailableWhenRegistryIsUnavailable() throws Exception {
        when(identityCheckService.check(any(), any())).thenThrow(new RegistryException(RegistryFailure.UNAVAILABLE));

        postCheck(VALID_BODY)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("REGISTRY_UNAVAILABLE"));
    }

    @Test
    void returnsServiceUnavailableWhenCircuitIsOpen() throws Exception {
        when(identityCheckService.check(any(), any())).thenThrow(new RegistryException(RegistryFailure.CIRCUIT_OPEN));

        postCheck(VALID_BODY)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("REGISTRY_CIRCUIT_OPEN"));
    }

    @Test
    void returnsBadGatewayWhenRegistryRejectsRequest() throws Exception {
        when(identityCheckService.check(any(), any()))
                .thenThrow(new RegistryException(RegistryFailure.REQUEST_REJECTED));

        postCheck(VALID_BODY)
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("REGISTRY_REQUEST_REJECTED"));
    }

    private ResultActions postCheck(String body) throws Exception {
        return mockMvc.perform(post("/api/v1/identity-checks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
