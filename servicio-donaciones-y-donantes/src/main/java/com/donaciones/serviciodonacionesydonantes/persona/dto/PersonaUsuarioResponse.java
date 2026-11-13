package com.donaciones.serviciodonacionesydonantes.persona.dto;

import java.util.UUID;

/**
 * Persona vista desde su usuario. idDonante es el id del donante (igual a idPersona) si la persona es donante;
 * idEntidad el de la entidad beneficiaria si lo es. idUsuario es null si todavía no tiene usuario.
 */
public record PersonaUsuarioResponse(UUID idPersona, String idUsuario, String tipoPersona, UUID idDonante, UUID idEntidad) {
}
