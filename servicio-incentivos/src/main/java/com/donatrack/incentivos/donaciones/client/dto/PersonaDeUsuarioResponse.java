package com.donatrack.incentivos.donaciones.client.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Respuesta de donaciones GET /personas/por-usuario/{idUsuario}: la persona vinculada a un usuario. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PersonaDeUsuarioResponse(UUID idPersona, String idUsuario, String tipoPersona, UUID idDonante,
        UUID idEntidad) {
}
