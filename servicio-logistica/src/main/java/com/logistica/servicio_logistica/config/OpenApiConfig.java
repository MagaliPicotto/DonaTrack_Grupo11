package com.logistica.servicio_logistica.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI servicioLogisticaOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Servicio Logistica API")
            .version("v1")
            .description("Documentacion de endpoints del servicio de logistica"));
    }
}
