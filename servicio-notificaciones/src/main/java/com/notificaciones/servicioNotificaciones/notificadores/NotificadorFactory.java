package com.notificaciones.servicioNotificaciones.notificadores;

import org.springframework.stereotype.Component;

import com.notificaciones.servicioNotificaciones.models.TipoContacto;

@Component
public class NotificadorFactory {

    public NotificadorFactory() {}

    public Notificador obtenerNotificador(TipoContacto tipo) {
        return switch (tipo) {
            case EMAIL -> new NotificadorMail();
            case SMS -> new NotificadorSMS();
            case WHATSAPP -> new NotificadorWhatsApp();
            default -> throw new IllegalArgumentException("Tipo de contacto no soportado: " + tipo);
        };
    }
}
