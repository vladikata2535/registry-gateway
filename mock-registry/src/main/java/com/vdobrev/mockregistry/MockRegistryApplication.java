package com.vdobrev.mockregistry;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MockRegistryApplication {

    public static void main(String[] args) {
        SpringApplication.run(MockRegistryApplication.class, args);
    }
}
