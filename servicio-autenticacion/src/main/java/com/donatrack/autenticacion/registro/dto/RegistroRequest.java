package com.donatrack.autenticacion.registro.dto;

import com.donatrack.autenticacion.usuario.dominio.Rol;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Registro de una persona que se da de alta sola: donante o entidad beneficiaria (R3). */
public record RegistroRequest(
    @Schema(example = "lucia.gomez@example.com") @NotBlank @Email String email,
    @Schema(example = "UnaClaveSegura1") @NotBlank @Size(min = 8, message = "debe tener al menos 8 caracteres") String contrasena,
    @Schema(example = "DONANTE", allowableValues = {"DONANTE", "ENTIDAD_BENEFICIARIA"}) @NotNull Rol tipo,
    @Schema(example = "Lucía") String nombre,
    @Schema(example = "Gómez") String apellido
) {
}
