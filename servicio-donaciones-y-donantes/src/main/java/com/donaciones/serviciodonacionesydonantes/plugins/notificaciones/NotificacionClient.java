package com.donaciones.serviciodonacionesydonantes.plugins.notificaciones;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.dto.NotificadorDTO;

@Service
public class NotificacionClient {

    private static final Logger log = LoggerFactory.getLogger(NotificacionClient.class);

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

        publicar(new NotificadorDTO(tipoContacto, contacto.getDetalle(), mensaje), tipoContacto);
    }

    /** Mail a una dirección que no es un contacto cargado (por ejemplo, el de una persona administradora). */
    public void enviarMail(String email, String mensaje) {
        publicar(new NotificadorDTO("MAIL", email, mensaje), "MAIL");
    }

    private void publicar(NotificadorDTO mensajeCola, String tipoContacto) {
        try {
            rabbitTemplate.convertAndSend(colaNotificaciones, mensajeCola);
            log.debug("Notificación publicada en RabbitMQ: cola={}, medio={}", colaNotificaciones, tipoContacto);
        } catch (AmqpException e) {
            log.error("Falló la publicación de la notificación en RabbitMQ: cola={}, medio={}, error={}",
                colaNotificaciones, tipoContacto, e.getClass().getSimpleName());
            throw new RuntimeException("No se pudo encolar la notificación", e);
        }
    }
}
