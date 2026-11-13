package com.donatrack.autenticacion.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Misma cola y formato (JSON) que usan donaciones e incentivos para hablar con el servicio de notificaciones. */
@Configuration
public class RabbitMQConfig {

    @Bean
    public Queue colaNotificaciones(@Value("${spring.rabbitmq.name}") String nombreCola) {
        return new Queue(nombreCola, true);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
