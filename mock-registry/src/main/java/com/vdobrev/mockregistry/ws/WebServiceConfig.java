package com.vdobrev.mockregistry.ws;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.server.SmartEndpointInterceptor;
import org.springframework.ws.soap.server.endpoint.interceptor.PayloadRootSmartSoapEndpointInterceptor;
import org.springframework.ws.soap.server.endpoint.interceptor.PayloadValidatingInterceptor;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@Configuration(proxyBeanMethods = false)
class WebServiceConfig {

    static final String NAMESPACE = "urn:registry:person-identity:v1";
    static final String GET_PERSON_IDENTITY_REQUEST = "GetPersonIdentityRequest";

    @Bean
    XsdSchema personIdentitySchema() {
        return new SimpleXsdSchema(new ClassPathResource("xsd/person-identity.xsd"));
    }

    @Bean(name = "person-registry")
    DefaultWsdl11Definition personRegistryWsdl(XsdSchema personIdentitySchema) {
        var definition = new DefaultWsdl11Definition();
        definition.setPortTypeName("PersonRegistryPort");
        definition.setServiceName("PersonRegistryService");
        definition.setLocationUri("/ws");
        definition.setTargetNamespace(NAMESPACE);
        definition.setSchema(personIdentitySchema);
        return definition;
    }

    @Bean
    PayloadValidatingInterceptor payloadValidatingInterceptor(XsdSchema personIdentitySchema) {
        var interceptor = new PayloadValidatingInterceptor();
        interceptor.setXsdSchema(personIdentitySchema);
        interceptor.setValidateRequest(true);
        interceptor.setValidateResponse(true);
        return interceptor;
    }

    @Bean
    SmartEndpointInterceptor validatingEndpointInterceptor(PayloadValidatingInterceptor payloadValidatingInterceptor) {
        return new PayloadRootSmartSoapEndpointInterceptor(
                payloadValidatingInterceptor, NAMESPACE, GET_PERSON_IDENTITY_REQUEST);
    }
}
