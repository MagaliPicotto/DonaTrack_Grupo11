package com.donaciones.serviciodonacionesydonantes.registro.dto;

import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Registro de una entidad beneficiaria: su contraseña y los mismos datos que el alta de entidades (POST /entidades). */
public record RegistroEntidadRequest(
    @Schema(example = "UnaClaveSegura1") @NotBlank @Size(min = 8, message = "debe tener al menos 8 caracteres")
    String contrasena,
    @NotNull EntidadBeneficiariaDto datos
) {
}
