package com.vdobrev.registrygateway.registry;

import com.sun.xml.ws.developer.JAXWSProperties;
import com.vdobrev.registrygateway.registry.soap.PersonRegistryPort;
import com.vdobrev.registrygateway.registry.soap.PersonRegistryService;
import jakarta.xml.ws.BindingProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class RegistryClientConfig {

    @Bean
    PersonRegistryPort personRegistryPort(RegistryProperties properties) {
        var port = new PersonRegistryService().getPersonRegistryPortSoap11();
        var requestContext = ((BindingProvider) port).getRequestContext();
        requestContext.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, properties.endpoint().toString());
        requestContext.put(JAXWSProperties.CONNECT_TIMEOUT, Math.toIntExact(properties.connectTimeout().toMillis()));
        requestContext.put(JAXWSProperties.REQUEST_TIMEOUT, Math.toIntExact(properties.readTimeout().toMillis()));
        return port;
    }

    @Bean
    RegistryClient registryClient(PersonRegistryPort personRegistryPort) {
        return new SoapRegistryClient(personRegistryPort);
    }
}
