package com.donatrack.autenticacion.chofer.dto;

import java.time.LocalDate;

import com.donatrack.autenticacion.usuario.dominio.Usuario;

/** Chofer tal como lo guarda Keycloak. activo es false si fue dado de baja. */
public record ChoferResponse(
    String id,
    String email,
    String nombre,
    String apellido,
    LocalDate fechaAlta,
    boolean activo
) {

    public static ChoferResponse de(Usuario usuario) {
        return new ChoferResponse(usuario.getId(), usuario.getEmail(), usuario.getNombre(), usuario.getApellido(),
            usuario.getFechaAlta(), usuario.estaActivo());
    }
}
