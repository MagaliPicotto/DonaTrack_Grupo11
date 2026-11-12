package com.donatrack.autenticacion.donaciones.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Persona de donaciones vista desde el usuario: su id, a qué usuario está vinculada (null si todavía no tiene) y si
 * es donante (idDonante, que coincide con idPersona) y/o entidad beneficiaria (idEntidad).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PersonaUsuario(UUID idPersona, String idUsuario, String tipoPersona, UUID idDonante, UUID idEntidad) {

    public boolean tieneUsuario() {
        return idUsuario != null && !idUsuario.isBlank();
    }

    public boolean esDonante() {
        return idDonante != null;
    }
}
