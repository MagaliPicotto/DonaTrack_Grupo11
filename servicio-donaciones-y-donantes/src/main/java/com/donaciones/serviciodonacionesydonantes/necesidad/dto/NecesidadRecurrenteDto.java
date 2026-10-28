package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import java.time.LocalDate;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;

import io.swagger.v3.oas.annotations.media.Schema;

public record NecesidadRecurrenteDto(
    @Schema(example = "Leche")
    String subcategoria,
    @Schema(example = "Leche para el desayuno del comedor")
    String descripcion,
    @Schema(example = "50")
    float cantidadSolicitada,
    @Schema(example = "MENSUAL")
    TipoPeriodo tipoPeriodo,
    @Schema(example = "2026-11-01", description = "Opcional. Por defecto es hoy; no puede ser anterior a hoy.")
    LocalDate inicioPeriodo
) implements NecesidadDto {}
