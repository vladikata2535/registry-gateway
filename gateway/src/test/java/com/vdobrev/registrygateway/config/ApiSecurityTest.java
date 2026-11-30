package com.vdobrev.registrygateway.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.vdobrev.registrygateway.audit.AuditService;
import com.vdobrev.registrygateway.identity.IdentityCheckService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(properties = "gateway.security.api-keys=first-test-key,second-test-key")
@Import({SecurityConfig.class, ProblemAuthenticationEntryPoint.class})
@EnableConfigurationProperties(ApiKeyProperties.class)
class ApiSecurityTest {

    private static final String CHECK_PATH = "/api/v1/identity-checks/{checkId}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IdentityCheckService identityCheckService;

    @MockitoBean
    private AuditService auditService;

    @BeforeEach
    void setUp() {
        when(auditService.find(any())).thenReturn(Optional.empty());
    }

    @Test
    void rejectsRequestWithoutApiKey() throws Exception {
        mockMvc.perform(get(CHECK_PATH, UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }

    @Test
    void rejectsRequestWithUnknownApiKey() throws Exception {
        mockMvc.perform(get(CHECK_PATH, UUID.randomUUID()).header("X-Api-Key", "guessed-key"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsAnyConfiguredApiKey() throws Exception {
        mockMvc.perform(get(CHECK_PATH, UUID.randomUUID()).header("X-Api-Key", "second-test-key"))
                .andExpect(status().isNotFound());
    }

    @Test
    void addsSecurityHeadersToResponses() throws Exception {
        mockMvc.perform(get(CHECK_PATH, UUID.randomUUID()).header("X-Api-Key", "first-test-key"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"));
    }
}
