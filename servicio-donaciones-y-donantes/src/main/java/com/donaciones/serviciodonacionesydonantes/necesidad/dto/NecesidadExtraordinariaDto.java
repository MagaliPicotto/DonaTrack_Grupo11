package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;

public record NecesidadExtraordinariaDto(
    @Schema(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    UUID id,
    @Schema(example = "Ropa")
    String subcategoria,
    @Schema(example = "Abrigos por ola de frío")
    String descripcion,
    @Schema(example = "30")
    float cantidadSolicitada,
    @Schema(example = "Emergencia climática")
    String situacion
) implements NecesidadDto {}
