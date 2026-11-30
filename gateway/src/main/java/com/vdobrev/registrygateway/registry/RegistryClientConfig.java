package com.vdobrev.registrygateway.registry;

import com.sun.xml.ws.developer.JAXWSProperties;
import com.vdobrev.registrygateway.registry.soap.PersonRegistryPort;
import com.vdobrev.registrygateway.registry.soap.PersonRegistryService;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.handler.Handler;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;

@Configuration(proxyBeanMethods = false)
class RegistryClientConfig {

    static final String RESILIENCE_INSTANCE = "registry";

    @Bean
    PersonRegistryPort personRegistryPort(RegistryProperties properties) {
        var port = new PersonRegistryService().getPersonRegistryPortSoap11();
        var bindingProvider = (BindingProvider) port;
        bindingProvider.getBinding().setHandlerChain(List.<Handler>of(new RequestIdPropagationHandler()));
        var requestContext = bindingProvider.getRequestContext();
        requestContext.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, properties.endpoint().toString());
        requestContext.put(JAXWSProperties.CONNECT_TIMEOUT, Math.toIntExact(properties.connectTimeout().toMillis()));
        requestContext.put(JAXWSProperties.REQUEST_TIMEOUT, Math.toIntExact(properties.readTimeout().toMillis()));
        return port;
    }

    @Bean
    RegistryClient registryClient(
            PersonRegistryPort personRegistryPort,
            TimeLimiterRegistry timeLimiterRegistry,
            CircuitBreakerRegistry circuitBreakerRegistry,
            RetryRegistry retryRegistry,
            AsyncTaskExecutor registryCallExecutor,
            MeterRegistry meterRegistry) {
        return new ResilientRegistryClient(
                new SoapRegistryClient(personRegistryPort, meterRegistry),
                timeLimiterRegistry.timeLimiter(RESILIENCE_INSTANCE),
                circuitBreakerRegistry.circuitBreaker(RESILIENCE_INSTANCE),
                retryRegistry.retry(RESILIENCE_INSTANCE),
                registryCallExecutor);
    }
}
