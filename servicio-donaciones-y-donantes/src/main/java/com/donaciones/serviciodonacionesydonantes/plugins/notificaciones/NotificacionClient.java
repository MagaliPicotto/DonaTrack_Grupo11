package com.donaciones.serviciodonacionesydonantes.plugins.notificaciones;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.dto.NotificadorDTO;

@Service
public class NotificacionClient {

    private final RabbitTemplate rabbitTemplate;

    @Value("${spring.rabbitmq.name}")
    private String colaNotificaciones;

    public NotificacionClient(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void enviarNotificacion(Contacto contacto, String mensaje) {
        String tipoContacto;

        switch (contacto.getTipo()) {
            case MAIL -> tipoContacto = "MAIL";
            case WHATSAPP -> tipoContacto = "WHATSAPP";
            case SMS -> tipoContacto = "SMS";
            default -> throw new IllegalArgumentException("Tipo de contacto no soportado: " + contacto.getTipo());
        }

        NotificadorDTO mensajeCola = new NotificadorDTO(tipoContacto, contacto.getDetalle(), mensaje);

        try {
            rabbitTemplate.convertAndSend(colaNotificaciones, mensajeCola);
        } catch (AmqpException e) {
            System.err.println("Error al encolar la notificación: " + e.getMessage());
            throw new RuntimeException("No se pudo encolar la notificación", e);
        }
    }
}
