package com.novaid;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NovaidBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(NovaidBackendApplication.class, args);
    }
}
