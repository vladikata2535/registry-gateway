package com.vdobrev.mockregistry.chaos;

import org.springframework.ws.soap.server.endpoint.annotation.FaultCode;
import org.springframework.ws.soap.server.endpoint.annotation.SoapFault;

@SoapFault(faultCode = FaultCode.SERVER, faultStringOrReason = "Registry temporarily unavailable")
public class RegistryUnavailableException extends RuntimeException {

    RegistryUnavailableException() {
        super("Registry temporarily unavailable");
    }
}
