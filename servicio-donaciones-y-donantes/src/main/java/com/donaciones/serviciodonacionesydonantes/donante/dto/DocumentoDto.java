package com.donaciones.serviciodonacionesydonantes.donante.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record DocumentoDto(
    @Schema(example = "DNI", allowableValues = {"DNI", "CUIT", "PASAPORTE"})
    String tipo,
    @Schema(example = "40111222")
    String detalle
) {}

