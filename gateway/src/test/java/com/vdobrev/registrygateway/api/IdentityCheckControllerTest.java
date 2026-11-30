package com.vdobrev.registrygateway.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vdobrev.registrygateway.identity.IdentityCheckService;
import com.vdobrev.registrygateway.registry.RegistryException;
import com.vdobrev.registrygateway.registry.RegistryFailure;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(IdentityCheckController.class)
class IdentityCheckControllerTest {

    private static final String VALID_BODY = """
            {"personalNumber": "8503141047", "documentNumber": "645128730"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IdentityCheckService identityCheckService;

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
