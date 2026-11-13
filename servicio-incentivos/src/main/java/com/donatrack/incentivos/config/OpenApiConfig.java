package com.donatrack.incentivos.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI servicioIncentivosOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Servicio Incentivos API")
            .version("v1")
            .description("Documentacion de endpoints del servicio de incentivos"))
            // Botón "Authorize" de Swagger: token de usuario (POST /api/login de autenticación) o el token interno.
            .components(new Components().addSecuritySchemes("bearer", new SecurityScheme()
                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
            .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
