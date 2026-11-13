package com.donatrack.autenticacion.donante.dto;

import java.util.UUID;

/** personaExistente es true si el donante ya estaba cargado en donaciones y solo se le otorgó el usuario. */
public record AltaDonanteResponse(UUID idPersona, String idUsuario, String email, boolean personaExistente) {
}
