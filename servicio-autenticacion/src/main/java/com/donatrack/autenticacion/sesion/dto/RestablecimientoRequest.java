package com.donatrack.autenticacion.sesion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RestablecimientoRequest(
    @Schema(description = "Token del link que llegó por mail") @NotBlank String token,
    @Schema(example = "UnaClaveSegura1") @NotBlank @Size(min = 8, message = "debe tener al menos 8 caracteres")
    String contrasenaNueva
) {
}
