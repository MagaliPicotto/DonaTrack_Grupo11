package com.donatrack.incentivos.notificaciones.client.dto;

import com.donatrack.incentivos.donaciones.dominio.TipoContacto;

public record EnviarNotificacionRequest(
    TipoContacto tipoContacto,
    String detalleContacto,
    String mensaje
) {
}
