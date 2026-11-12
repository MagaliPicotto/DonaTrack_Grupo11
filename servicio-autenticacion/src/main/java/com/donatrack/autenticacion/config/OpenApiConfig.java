package com.donatrack.autenticacion.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI servicioAutenticacionOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Servicio de Autenticación API")
                .version("v1")
                .description("Login, validación de tokens y gestión de usuarios de DonaTrack sobre Keycloak"))
            // Botón "Authorize" de Swagger: token de usuario (POST /api/login) o el token interno.
            .components(new Components().addSecuritySchemes("bearer", new SecurityScheme()
                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
