package com.vdobrev.mockregistry.ws;

import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.serverOrReceiverFault;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.ws.test.server.MockWebServiceClient;
import org.springframework.xml.transform.StringSource;

@SpringBootTest(properties = {
        "registry.chaos.min-latency=0ms",
        "registry.chaos.max-latency=0ms",
        "registry.chaos.fault-rate=1"
})
class PersonIdentityEndpointFaultTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void returnsServerFaultWhenChaosInjectsFailure() {
        var client = MockWebServiceClient.createClient(applicationContext);

        client.sendRequest(withPayload(new StringSource("""
                        <r:GetPersonIdentityRequest xmlns:r="urn:registry:person-identity:v1">
                            <r:personalNumber>8503141047</r:personalNumber>
                            <r:documentNumber>645128730</r:documentNumber>
                            <r:requestId>3f1c2a4e-8b7d-4c1e-9a6f-2d5b8e7c1a90</r:requestId>
                        </r:GetPersonIdentityRequest>
                        """)))
                .andExpect(serverOrReceiverFault("Registry temporarily unavailable"));
    }
}
