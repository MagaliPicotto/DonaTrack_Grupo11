package com.donatrack.autenticacion.chofer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Datos de un chofer (alta y modificación). La contraseña inicial es temporal y le llega por mail. */
public record DatosChoferRequest(
    @Schema(example = "jorge.paz@donatrack.com") @NotBlank @Email String email,
    @Schema(example = "Jorge") @NotBlank String nombre,
    @Schema(example = "Paz") @NotBlank String apellido
) {
}
