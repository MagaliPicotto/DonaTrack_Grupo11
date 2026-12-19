package com.donatrack.incentivos.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Hilos para mandar los hitos a n8n sin frenar el pedido que completó la misión: n8n responde recién al terminar
 * su flujo (generar la imagen y publicar), que tarda alrededor de 40 segundos.
 */
@Configuration
public class EjecutorDifusionesConfig {

    @Bean
    public ThreadPoolTaskExecutor ejecutorDifusiones() {
        ThreadPoolTaskExecutor ejecutor = new ThreadPoolTaskExecutor();
        ejecutor.setCorePoolSize(2);
        ejecutor.setMaxPoolSize(2);
        ejecutor.setQueueCapacity(100);
        ejecutor.setThreadNamePrefix("difusion-hito-");
        return ejecutor;
    }
}
