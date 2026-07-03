package com.donatrack.incentivos.notificaciones.client.dto;

public record EnviarNotificacionRequest(
    String tipoContacto,
    String detalleContacto,
    String mensaje
) {
}
