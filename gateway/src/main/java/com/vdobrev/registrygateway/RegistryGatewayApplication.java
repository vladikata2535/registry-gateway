package com.vdobrev.registrygateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RegistryGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(RegistryGatewayApplication.class, args);
    }
}
