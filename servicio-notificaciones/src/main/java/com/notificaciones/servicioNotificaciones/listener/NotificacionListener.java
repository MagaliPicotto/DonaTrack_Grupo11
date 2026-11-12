package com.notificaciones.servicioNotificaciones.listener;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.notificaciones.servicioNotificaciones.dtos.NotificacionDto;
import com.notificaciones.servicioNotificaciones.service.NotificacionService;

@Component
public class NotificacionListener {

    private final NotificacionService notificacionService;

    public NotificacionListener(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @RabbitListener(queues = "${spring.rabbitmq.name}")
    public void recibirNotificacion(NotificacionDto notificacionDto) {
        try {
            notificacionService.enviarNotificacion(
                notificacionDto.getTipoContacto(),
                notificacionDto.getDetalleContacto(),
                notificacionDto.getMensaje()
            );
        } catch (IllegalArgumentException e) {
            // Mensaje inválido (por ejemplo, sin tipo de contacto): se descarta. Sin esto Rabbit lo reencola para siempre.
            throw new AmqpRejectAndDontRequeueException("Notificación inválida descartada: " + e.getMessage(), e);
        }
    }
}
