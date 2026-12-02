package com.donatrack.autenticacion.usuario.dto;

import com.donatrack.autenticacion.usuario.dominio.Rol;

import jakarta.validation.constraints.NotNull;

/** Rol que se le da a un usuario que completó su registro (DONANTE o ENTIDAD_BENEFICIARIA). */
public record AsignacionRolRequest(@NotNull Rol rol) {
}
