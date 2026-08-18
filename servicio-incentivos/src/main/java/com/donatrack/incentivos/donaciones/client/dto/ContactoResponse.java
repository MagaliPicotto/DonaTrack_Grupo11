package com.donatrack.incentivos.donaciones.client.dto;

public record ContactoResponse(
    String tipo,
    String detalle,
    Boolean esPredeterminado
) {
}
