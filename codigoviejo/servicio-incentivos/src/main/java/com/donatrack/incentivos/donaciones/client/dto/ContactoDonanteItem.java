package com.donatrack.incentivos.donaciones.client.dto;

public record ContactoDonanteItem(
    String tipo,
    String detalle,
    Boolean esPredeterminado
) {
}
