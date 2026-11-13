package com.donatrack.autenticacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ServicioAutenticacionApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServicioAutenticacionApplication.class, args);
    }
}
