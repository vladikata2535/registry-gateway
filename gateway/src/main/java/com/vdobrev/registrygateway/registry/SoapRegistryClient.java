package com.vdobrev.registrygateway.registry;

import com.vdobrev.registrygateway.registry.soap.PersonRegistryPort;
import jakarta.xml.ws.WebServiceException;
import jakarta.xml.ws.soap.SOAPFaultException;
import java.util.Optional;
import java.util.Set;

final class SoapRegistryClient implements RegistryClient {

    private static final Set<String> CLIENT_FAULT_CODES = Set.of("Client", "Sender");

    private final PersonRegistryPort port;

    SoapRegistryClient(PersonRegistryPort port) {
        this.port = port;
    }

    @Override
    public Optional<RegistryRecord> findIdentity(RegistryQuery query) {
        try {
            var response = port.getPersonIdentity(RegistryResponseMapper.toRequest(query));
            return RegistryResponseMapper.toRecord(response);
        } catch (SOAPFaultException e) {
            throw new RegistryException(classify(e));
        } catch (WebServiceException e) {
            throw new RegistryException(RegistryFailure.UNAVAILABLE, e);
        }
    }

    private static RegistryFailure classify(SOAPFaultException fault) {
        var faultCode = fault.getFault().getFaultCodeAsQName().getLocalPart();
        return CLIENT_FAULT_CODES.contains(faultCode)
                ? RegistryFailure.REQUEST_REJECTED
                : RegistryFailure.UNAVAILABLE;
    }
}
