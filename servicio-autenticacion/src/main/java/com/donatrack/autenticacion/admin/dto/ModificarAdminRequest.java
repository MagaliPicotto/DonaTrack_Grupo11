package com.donatrack.autenticacion.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Datos editables de un admin. La contraseña la cambia cada uno desde Keycloak ("olvidé mi contraseña"). */
public record ModificarAdminRequest(
    @Schema(example = "operador@donatrack.com") @NotBlank @Email String email,
    @Schema(example = "Carla") @NotBlank String nombre,
    @Schema(example = "Méndez") @NotBlank String apellido
) {
}
