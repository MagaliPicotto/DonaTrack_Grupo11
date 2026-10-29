package com.donatrack.incentivos.donaciones.client.dto;

import java.util.List;
import java.util.UUID;

public record PersonaDonanteResponse(
    UUID idPersona,
    String tipoPersona,
    String nombre,
    String apellido,
    String razonSocial,
    DocumentoResponse documento,
    List<ContactoResponse> contactos
) {
}
