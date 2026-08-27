package com.donatrack.incentivos.notificaciones.client;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.donatrack.incentivos.donaciones.dominio.TipoContacto;
import com.donatrack.incentivos.notificaciones.client.dto.EnviarNotificacionRequest;

@Component
public class RabbitClienteServicioNotificaciones implements ClienteServicioNotificaciones {

    private final RabbitTemplate rabbitTemplate;

    @Value("${spring.rabbitmq.name}")
    private String colaNotificaciones;

    public RabbitClienteServicioNotificaciones(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void enviarNotificacion(TipoContacto tipoContacto, String detalleContacto, String mensaje) {
        EnviarNotificacionRequest mensajeCola = new EnviarNotificacionRequest(tipoContacto, detalleContacto, mensaje);

        try {
            rabbitTemplate.convertAndSend(colaNotificaciones, mensajeCola);
        } catch (AmqpException e) {
            throw new RuntimeException("No se pudo encolar la notificación", e);
        }
    }
}
