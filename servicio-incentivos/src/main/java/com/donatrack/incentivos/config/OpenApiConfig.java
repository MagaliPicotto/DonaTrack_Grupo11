package com.donatrack.incentivos.config;

import io.swagger.v3.oas.models.OpenAPI;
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
            .description("Documentacion de endpoints del servicio de incentivos"));
    }
}
