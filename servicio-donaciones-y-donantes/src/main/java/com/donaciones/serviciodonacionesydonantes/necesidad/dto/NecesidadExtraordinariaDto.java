package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record NecesidadExtraordinariaDto(
    @Schema(example = "2")
    int id,
    @Schema(example = "Ropa")
    String subcategoria,
    @Schema(example = "Abrigos por ola de frío")
    String descripcion,
    @Schema(example = "30")
    float cantidadSolicitada,
    @Schema(example = "Emergencia climática")
    String situacion
) implements NecesidadDto {}
