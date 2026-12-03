package com.notificaciones.servicioNotificaciones.notificadores;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.notificaciones.servicioNotificaciones.models.Notificacion;

@Component
public class NotificadorWhatsApp extends Notificador {

    private static final Logger log = LoggerFactory.getLogger(NotificadorWhatsApp.class);

    @Override
    public void enviarNotificacion(Notificacion notificacion) {
        String textoNotificacion = notificacion.getMensaje();

        log.info("[FAKE WHATSAPP] Notificación {} enviada por WhatsApp ({} caracteres)", notificacion.getId(), textoNotificacion.length());
    }
}
