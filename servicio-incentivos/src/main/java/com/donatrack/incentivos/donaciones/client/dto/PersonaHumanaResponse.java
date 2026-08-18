package com.donatrack.incentivos.donaciones.client.dto;

import java.util.List;

public record PersonaHumanaResponse(
    List<ContactoResponse> contactos,
    DocumentoResponse documento,
    String nombre,
    String apellido
) {
}
