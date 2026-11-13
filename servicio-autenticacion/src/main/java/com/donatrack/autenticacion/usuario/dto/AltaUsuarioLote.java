package com.donatrack.autenticacion.usuario.dto;

import java.util.UUID;

import com.donatrack.autenticacion.usuario.dominio.Rol;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Una persona de donaciones (por ejemplo, importada por CSV) a la que hay que darle usuario. */
public record AltaUsuarioLote(
    @NotNull UUID idPersona,
    @NotBlank @Email String email,
    String nombre,
    String apellido,
    @NotNull Rol rol
) {
}
