package com.vdobrev.mockregistry.ws;

import static com.vdobrev.mockregistry.ws.WebServiceConfig.GET_PERSON_IDENTITY_REQUEST;
import static com.vdobrev.mockregistry.ws.WebServiceConfig.NAMESPACE;

import com.vdobrev.mockregistry.chaos.ChaosSimulator;
import com.vdobrev.mockregistry.contract.GetPersonIdentityRequest;
import com.vdobrev.mockregistry.contract.GetPersonIdentityResponse;
import com.vdobrev.mockregistry.person.PersonDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

@Endpoint
class PersonIdentityEndpoint {

    private static final Logger log = LoggerFactory.getLogger(PersonIdentityEndpoint.class);

    private final PersonDirectory directory;
    private final ChaosSimulator chaos;

    PersonIdentityEndpoint(PersonDirectory directory, ChaosSimulator chaos) {
        this.directory = directory;
        this.chaos = chaos;
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = GET_PERSON_IDENTITY_REQUEST)
    @ResponsePayload
    GetPersonIdentityResponse getPersonIdentity(@RequestPayload GetPersonIdentityRequest request) {
        chaos.disrupt(request.getPersonalNumber());
        var response = directory.find(request.getPersonalNumber(), request.getDocumentNumber())
                .map(PersonIdentityResponses::found)
                .orElseGet(PersonIdentityResponses::notFound);
        log.info("Answered request {} with document status {}", request.getRequestId(), response.getDocumentStatus());
        return response;
    }
}
