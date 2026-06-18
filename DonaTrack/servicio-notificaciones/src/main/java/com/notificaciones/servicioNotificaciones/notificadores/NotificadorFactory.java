package com.notificaciones.servicioNotificaciones.notificadores;

import org.springframework.stereotype.Component;

import com.notificaciones.servicioNotificaciones.models.TipoContacto;

@Component
public class NotificadorFactory {

    public NotificadorFactory() {}

    public Notificador obtener(TipoContacto tipo) {
        return switch (tipo) {
            case MAIL -> new NotificadorMail();
            case SMS -> new NotificadorSMS();
            case WHATSAPP -> new NotificadorWhatsApp();
        };
    }
}
