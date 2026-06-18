package com.notificaciones.servicioNotificaciones.notificadores;

import org.springframework.stereotype.Component;

import com.notificaciones.servicioNotificaciones.models.TipoContacto;

@Component
public class NotificadorFactory {

    private final NotificadorMail notificadorMail;
    private final NotificadorSMS notificadorSMS;
    private final NotificadorWhatsApp notificadorWhatsApp;

    public NotificadorFactory() {
        this.notificadorMail = new NotificadorMail();
        this.notificadorSMS = new NotificadorSMS();
        this.notificadorWhatsApp = new NotificadorWhatsApp();
    }

    public Notificador obtener(TipoContacto tipo) {
        return switch (tipo) {
            case MAIL -> notificadorMail;
            case SMS -> notificadorSMS;
            case WHATSAPP -> notificadorWhatsApp;
        };
    }
}
