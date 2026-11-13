package com.donaciones.serviciodonacionesydonantes.registro.dto;

import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Registro de una persona donante: su contraseña y los mismos datos que el alta de donantes (POST /donantes). */
public record RegistroDonanteRequest(
    @Schema(example = "UnaClaveSegura1") @NotBlank @Size(min = 8, message = "debe tener al menos 8 caracteres")
    String contrasena,
    @NotNull CrearDonanteDTO datos
) {
}
