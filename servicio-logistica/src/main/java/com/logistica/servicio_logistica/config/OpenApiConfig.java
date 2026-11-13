package com.logistica.servicio_logistica.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI servicioLogisticaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Servicio de Logística - DonaTrack")
                        .description("API para la gestión de camiones, donaciones asignadas, entregas y rutas de distribución.")
                        .version("v1")
                        .contact(new Contact().name("DonaTrack - Grupo 11")))
            // Botón "Authorize" de Swagger: token de usuario (POST /api/login de autenticación) o el token interno.
            .components(new Components().addSecuritySchemes("bearer", new SecurityScheme()
                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
