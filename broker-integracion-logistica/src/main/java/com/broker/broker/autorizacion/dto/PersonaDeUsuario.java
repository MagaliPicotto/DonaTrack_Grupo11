package com.broker.broker.autorizacion.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Respuesta de donaciones GET /personas/por-usuario/{idUsuario}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PersonaDeUsuario(UUID idPersona, String idUsuario, String tipoPersona, UUID idDonante, UUID idEntidad) {
}
