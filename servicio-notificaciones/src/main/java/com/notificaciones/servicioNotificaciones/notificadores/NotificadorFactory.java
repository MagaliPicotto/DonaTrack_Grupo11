package com.notificaciones.servicioNotificaciones.notificadores;

import org.springframework.stereotype.Component;

import com.notificaciones.servicioNotificaciones.models.TipoContacto;

@Component
public class NotificadorFactory {

    private final NotificadorMail notificadorMail;
    private final NotificadorSMS notificadorSMS;
    private final NotificadorWhatsApp notificadorWhatsApp;

    public NotificadorFactory(
        NotificadorMail notificadorMail,
        NotificadorSMS notificadorSMS,
        NotificadorWhatsApp notificadorWhatsApp
    ) {
        this.notificadorMail = notificadorMail;
        this.notificadorSMS = notificadorSMS;
        this.notificadorWhatsApp = notificadorWhatsApp;
    }

    public Notificador obtenerNotificador(TipoContacto tipo) {
        return switch (tipo) {
            case MAIL -> notificadorMail;
            case SMS -> notificadorSMS;
            case WHATSAPP -> notificadorWhatsApp;
            default -> throw new IllegalArgumentException("Tipo de contacto no soportado: " + tipo);
        };
    }
}
