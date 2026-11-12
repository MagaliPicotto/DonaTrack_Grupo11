package com.donatrack.autenticacion.registro.dto;

import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Registro de una persona que se da de alta sola (R3). {@code datos} tiene el mismo formato que el alta en el
 * servicio de donaciones: el de POST /donantes para un DONANTE y el de POST /entidades para una ENTIDAD_BENEFICIARIA.
 * El contacto MAIL de esos datos es el email con el que va a ingresar.
 */
public record RegistroRequest(
    @Schema(example = "DONANTE", allowableValues = {"DONANTE", "ENTIDAD_BENEFICIARIA"}) @NotNull Rol tipo,
    @Schema(example = "UnaClaveSegura1") @NotBlank @Size(min = 8, message = "debe tener al menos 8 caracteres") String contrasena,
    @Schema(description = "Datos de la persona con el formato de POST /donantes o POST /entidades del servicio de donaciones")
    @NotNull JsonNode datos
) {
}
