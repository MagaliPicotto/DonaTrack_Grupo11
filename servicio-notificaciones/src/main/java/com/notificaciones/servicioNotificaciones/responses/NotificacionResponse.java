package com.notificaciones.servicioNotificaciones.responses;

import com.notificaciones.servicioNotificaciones.models.Notificacion;

public class NotificacionResponse {
    private final String mensaje;

    public NotificacionResponse(Notificacion notificacion) {
        String nombre_completo = notificacion.getDestinatario().getNombre() + " " + notificacion.getDestinatario().getApellido();
        this.mensaje = "Notificacion enviada a: " + nombre_completo + " con exito";
    }

    public String getMensaje() {
        return mensaje;
    }
}
