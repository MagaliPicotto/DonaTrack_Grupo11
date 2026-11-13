package com.donatrack.cliente.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import com.donatrack.cliente.seguridad.InterceptorTokenUsuario;

/** Clientes de las APIs de negocio. Todos mandan el token del usuario logueado (si hay uno). */
@Configuration
public class ClientesApiConfig {

    @Bean
    RestClient donacionesRestClient(RestClient.Builder builder, @Value("${app.donaciones.url}") String url,
            InterceptorTokenUsuario token) {
        return builder.clone().baseUrl(url).requestInterceptor(token).build();
    }

    @Bean
    RestClient incentivosRestClient(RestClient.Builder builder, @Value("${app.incentivos.url}") String url,
            InterceptorTokenUsuario token) {
        return builder.clone().baseUrl(url).requestInterceptor(token).build();
    }

    @Bean
    RestClient brokerRestClient(RestClient.Builder builder, @Value("${app.broker.url}") String url,
            InterceptorTokenUsuario token) {
        return builder.clone().baseUrl(url).requestInterceptor(token).build();
    }
}
