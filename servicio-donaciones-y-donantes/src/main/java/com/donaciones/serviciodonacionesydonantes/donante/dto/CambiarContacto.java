package com.donaciones.serviciodonacionesydonantes.donante.dto;

import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;

import io.swagger.v3.oas.annotations.media.Schema;

public record CambiarContacto(
    @Schema(example = "MAIL")
    TipoContacto tipo
) {}
