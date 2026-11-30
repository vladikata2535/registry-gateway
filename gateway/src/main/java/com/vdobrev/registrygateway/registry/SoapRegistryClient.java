package com.vdobrev.registrygateway.registry;

import com.vdobrev.registrygateway.registry.soap.PersonRegistryPort;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.xml.ws.WebServiceException;
import jakarta.xml.ws.soap.SOAPFaultException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

final class SoapRegistryClient implements RegistryClient {

    static final String REGISTRY_REQUESTS = "registry.requests";

    private static final Set<String> CLIENT_FAULT_CODES = Set.of("Client", "Sender");

    private final PersonRegistryPort port;
    private final MeterRegistry meterRegistry;

    SoapRegistryClient(PersonRegistryPort port, MeterRegistry meterRegistry) {
        this.port = port;
        this.meterRegistry = meterRegistry;
    }

    @Override
    public Optional<RegistryRecord> findIdentity(RegistryQuery query) {
        var sample = Timer.start(meterRegistry);
        var outcome = "success";
        try {
            var response = port.getPersonIdentity(RegistryResponseMapper.toRequest(query));
            return RegistryResponseMapper.toRecord(response);
        } catch (SOAPFaultException e) {
            var failure = classify(e);
            outcome = failure.name().toLowerCase(Locale.ROOT);
            throw new RegistryException(failure);
        } catch (WebServiceException e) {
            outcome = RegistryFailure.UNAVAILABLE.name().toLowerCase(Locale.ROOT);
            throw new RegistryException(RegistryFailure.UNAVAILABLE, e);
        } finally {
            sample.stop(Timer.builder(REGISTRY_REQUESTS)
                    .description("Latency of SOAP calls to the identity registry")
                    .tag("outcome", outcome)
                    .publishPercentileHistogram()
                    .register(meterRegistry));
        }
    }

    private static RegistryFailure classify(SOAPFaultException fault) {
        var faultCode = fault.getFault().getFaultCodeAsQName().getLocalPart();
        return CLIENT_FAULT_CODES.contains(faultCode)
                ? RegistryFailure.REQUEST_REJECTED
                : RegistryFailure.UNAVAILABLE;
    }
}
