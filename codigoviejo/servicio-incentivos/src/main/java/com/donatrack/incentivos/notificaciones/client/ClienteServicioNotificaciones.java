package com.donatrack.incentivos.notificaciones.client;

public interface ClienteServicioNotificaciones {

    void enviarNotificacion(String tipoContacto, String detalleContacto, String mensaje);
}
