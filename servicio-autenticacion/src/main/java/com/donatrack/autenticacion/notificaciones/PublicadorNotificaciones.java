package com.donatrack.autenticacion.notificaciones;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Envía los mails de credenciales (bienvenida con contraseña temporal y link de recuperación) por la cola del
 * servicio de notificaciones. Las contraseñas temporales y los links solo salen de este servicio por acá, nunca hacia
 * otros servicios de DonaTrack.
 */
@Component
public class PublicadorNotificaciones {

    private static final Logger log = LoggerFactory.getLogger(PublicadorNotificaciones.class);

    private final RabbitTemplate rabbitTemplate;
    private final String cola;

    public PublicadorNotificaciones(RabbitTemplate rabbitTemplate, @Value("${spring.rabbitmq.name}") String cola) {
        this.rabbitTemplate = rabbitTemplate;
        this.cola = cola;
    }

    public void enviarBienvenida(String email, String contrasenaTemporal) {
        enviar(email, """
            ¡Bienvenido/a a DonaTrack!

            Ya tenés un usuario para ingresar a la plataforma:
              Usuario: %s
              Contraseña temporal: %s

            Por seguridad, al ingresar por primera vez vas a tener que elegir una contraseña nueva.
            """.formatted(email, contrasenaTemporal));
    }

    public void enviarRecuperacion(String email, String link, Duration vigencia) {
        enviar(email, """
            Recibimos un pedido para restablecer la contraseña de tu cuenta de DonaTrack.

            Para elegir una contraseña nueva, entrá a este link (vale por %d minutos y se puede usar una sola vez):
            %s

            Si no lo pediste, ignorá este mail: tu contraseña sigue siendo la misma.
            """.formatted(vigencia.toMinutes(), link));
    }

    /**
     * Si la cola no está disponible se registra el error y no se corta la operación: el usuario ya quedó creado
     * y puede pedir una contraseña nueva con "olvidé mi contraseña".
     */
    private void enviar(String email, String mensaje) {
        try {
            rabbitTemplate.convertAndSend(cola, NotificacionMail.a(email, mensaje));
        } catch (AmqpException e) {
            log.error("No se pudo encolar el mail en la cola {}: {}", cola, e.getClass().getSimpleName());
        }
    }
}
