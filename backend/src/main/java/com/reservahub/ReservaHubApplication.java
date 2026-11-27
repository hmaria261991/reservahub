package com.reservahub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ReservaHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReservaHubApplication.class, args);
    }
}
