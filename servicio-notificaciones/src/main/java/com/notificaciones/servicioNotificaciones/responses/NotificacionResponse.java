package com.notificaciones.servicioNotificaciones.responses;

import com.notificaciones.servicioNotificaciones.models.Notificacion;

public class NotificacionResponse {
    private final String mensaje;

    public NotificacionResponse(Notificacion notificacion) {
        this.mensaje = "Notificacion enviada a: " + notificacion.getContacto().getDetalle() + " con exito";
    }

    public String getMensaje() {
        return mensaje;
    }
}
