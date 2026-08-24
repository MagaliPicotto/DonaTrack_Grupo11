package com.donatrack.incentivos.notificaciones.client;

public interface ClienteServicioNotificaciones {

    void enviarNotificacion(Long idDestinatario, String mensaje);
}
