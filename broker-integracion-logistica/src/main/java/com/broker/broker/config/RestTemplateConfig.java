package com.broker.broker.config;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import com.broker.broker.seguridad.InterceptorTokenInterno;

/**
 * RestTemplate para hablar con logística. Lleva el token interno en cada pedido y usa el HttpClient del JDK, que
 * soporta PATCH (lo necesita el CRUD de camiones). HTTP/1.1 forzado y timeouts para no quedar colgado; el de lectura
 * es largo porque el servicio de logística en Render tarda en despertar.
 */
@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate(InterceptorTokenInterno tokenInterno) {
        HttpClient httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(httpClient);
        fabrica.setReadTimeout(Duration.ofSeconds(90));

        RestTemplate restTemplate = new RestTemplate(fabrica);
        restTemplate.getInterceptors().add(tokenInterno);
        return restTemplate;
    }
}
