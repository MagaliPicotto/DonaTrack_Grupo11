package com.donatrack.cliente.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class DonacionesClientConfig {

    @Bean
    RestClient donacionesRestClient(RestClient.Builder builder, @Value("${app.donaciones.url}") String baseUrl) {
        return builder.baseUrl(baseUrl).build();
    }

}
