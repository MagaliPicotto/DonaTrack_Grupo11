package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record EntregaFallidaRequest(
    @Schema(example = "[1, 2, 3]")
    List<Integer> ids,
    @Schema(example = "Tocamos timbre pero nadie respondió")
    String justificacion
) {
}
