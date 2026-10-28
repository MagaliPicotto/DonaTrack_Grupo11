package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.UUID;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record EntregaFallidaRequest(
    @Schema(example = "[\"3fa85f64-5717-4562-b3fc-2c963f66afa6\", \"9b2c7e1a-4d3f-4f6e-8a51-0c1d2e3f4a5b\"]")
    List<UUID> ids,
    @Schema(example = "Tocamos timbre pero nadie respondió")
    String justificacion
) {
}
