package com.donatrack.incentivos.notificaciones.client.dto;

public record EnviarNotificacionRequest(
    Long idDestinatario,
    String mensaje
) {
}
