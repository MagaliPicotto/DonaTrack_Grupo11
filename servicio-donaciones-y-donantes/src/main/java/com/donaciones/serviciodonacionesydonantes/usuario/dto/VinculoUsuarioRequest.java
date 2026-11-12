package com.donaciones.serviciodonacionesydonantes.usuario.dto;

import jakarta.validation.constraints.NotBlank;

public record VinculoUsuarioRequest(@NotBlank String idUsuario) {
}
