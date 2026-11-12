package com.donatrack.autenticacion.admin.dto;

import java.time.LocalDate;

import com.donatrack.autenticacion.usuario.dominio.Usuario;

/** Admin tal como lo guarda Keycloak. activo es false si fue dado de baja. */
public record AdminResponse(
    String id,
    String email,
    String nombre,
    String apellido,
    LocalDate fechaAlta,
    boolean activo
) {

    public static AdminResponse de(Usuario usuario) {
        return new AdminResponse(usuario.getId(), usuario.getEmail(), usuario.getNombre(), usuario.getApellido(),
            usuario.getFechaAlta(), usuario.estaActivo());
    }
}
