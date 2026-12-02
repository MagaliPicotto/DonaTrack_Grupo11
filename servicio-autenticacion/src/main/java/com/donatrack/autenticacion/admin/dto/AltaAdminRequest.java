package com.donatrack.autenticacion.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AltaAdminRequest(
    @Schema(example = "operador@donatrack.com") @NotBlank @Email String email,
    /** Opcional: sin contraseña se genera una temporal y le llega por mail (igual que a los choferes). */
    @Schema(example = "UnaClaveSegura1", nullable = true) @Size(min = 8, message = "debe tener al menos 8 caracteres") String contrasena,
    @Schema(example = "Carla") @NotBlank String nombre,
    @Schema(example = "Méndez") @NotBlank String apellido
) {
}
