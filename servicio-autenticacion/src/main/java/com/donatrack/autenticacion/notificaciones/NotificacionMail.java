package com.donatrack.autenticacion.notificaciones;

/**
 * Mensaje para la cola del servicio de notificaciones. Mismos campos que el NotificadorDTO de donaciones
 * (tipoContacto, detalleContacto, mensaje), que es lo que espera el listener de notificaciones.
 */
public record NotificacionMail(String tipoContacto, String detalleContacto, String mensaje) {

    public static NotificacionMail a(String email, String mensaje) {
        return new NotificacionMail("MAIL", email, mensaje);
    }
}
