package com.notificaciones.servicioNotificaciones.notificadores;

import com.notificaciones.servicioNotificaciones.models.Notificacion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.notificaciones.servicioNotificaciones.models.Notificacion;

@Component
public class NotificadorWhatsApp extends Notificador {

    private static final Logger log = LoggerFactory.getLogger(NotificadorWhatsApp.class);

    @Override
    public void enviarNotificacion(Notificacion notificacion) {
        String detalleContacto = notificacion.getContacto().getDetalle();
        String textoNotificacion = notificacion.getMensaje();
        log.info("[FAKE WHATSAPP] Enviando a {}: {}", detalleContacto, textoNotificacion);
    }
}
