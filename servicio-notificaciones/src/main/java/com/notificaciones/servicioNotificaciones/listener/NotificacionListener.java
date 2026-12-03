package com.notificaciones.servicioNotificaciones.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.notificaciones.servicioNotificaciones.dtos.NotificacionDto;
import com.notificaciones.servicioNotificaciones.service.NotificacionService;

@Component
public class NotificacionListener {

    private static final Logger log = LoggerFactory.getLogger(NotificacionListener.class);

    private final NotificacionService notificacionService;

    public NotificacionListener(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @RabbitListener(queues = "${spring.rabbitmq.name}")
    public void recibirNotificacion(NotificacionDto notificacionDto) {
        log.info("Notificación recibida de la cola: tipo de contacto {}", notificacionDto.getTipoContacto());
        try {
            notificacionService.enviarNotificacion(
                notificacionDto.getTipoContacto(),
                notificacionDto.getDetalleContacto(),
                notificacionDto.getMensaje()
            );
        } catch (IllegalArgumentException e) {
            // Mensaje inválido (por ejemplo, sin tipo de contacto): se descarta. Sin esto Rabbit lo reencola para siempre.
            log.warn("Notificación inválida descartada: {}", e.getMessage());
            throw new AmqpRejectAndDontRequeueException("Notificación inválida descartada: " + e.getMessage(), e);
        }
    }
}
