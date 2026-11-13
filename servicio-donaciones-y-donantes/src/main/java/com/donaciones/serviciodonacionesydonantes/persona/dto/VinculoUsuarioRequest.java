package com.donaciones.serviciodonacionesydonantes.persona.dto;

import jakarta.validation.constraints.NotBlank;

public record VinculoUsuarioRequest(@NotBlank String idUsuario) {
}
