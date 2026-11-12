package com.donatrack.autenticacion.sesion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @Schema(example = "admin@donatrack.com") @NotBlank String email,
    @Schema(example = "admin123") @NotBlank String contrasena
) {
}
