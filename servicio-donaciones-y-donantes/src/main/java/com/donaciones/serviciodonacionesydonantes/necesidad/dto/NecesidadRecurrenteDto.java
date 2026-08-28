package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import java.time.LocalDate;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;

import io.swagger.v3.oas.annotations.media.Schema;

public record NecesidadRecurrenteDto(
    @Schema(example = "1")
    int id,
    @Schema(example = "Leche")
    String subcategoria,
    @Schema(example = "Leche para el desayuno del comedor")
    String descripcion,
    @Schema(example = "50")
    float cantidadSolicitada,
    @Schema(example = "MENSUAL")
    TipoPeriodo tipoPeriodo,
    @Schema(example = "2026-09-01")
    LocalDate inicioPeriodo
) implements NecesidadDto {}
