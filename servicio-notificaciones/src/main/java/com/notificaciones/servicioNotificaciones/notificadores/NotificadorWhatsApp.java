package com.notificaciones.servicioNotificaciones.notificadores;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class NotificadorWhatsApp extends Notificador {

    private static final Logger log = LoggerFactory.getLogger(NotificadorWhatsApp.class);

    @Override
    public void enviarNotificacion(String detalleContacto, String textoNotificacion) {
        log.info("[FAKE WHATSAPP] Enviando a {}: {}", detalleContacto, textoNotificacion);
    }
}
