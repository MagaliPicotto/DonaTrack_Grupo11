package com.logistica.servicio_logistica.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI servicioLogisticaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Servicio de Logística - DonaTrack")
                        .description("API para la gestión de camiones, donaciones asignadas, entregas y rutas de distribución.")
                        .version("v1")
                        .contact(new Contact().name("DonaTrack - Grupo 11")));
    }
}
