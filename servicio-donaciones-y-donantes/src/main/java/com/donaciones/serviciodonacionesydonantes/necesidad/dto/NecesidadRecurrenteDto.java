package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import java.time.LocalDate;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;

public record NecesidadRecurrenteDto(
    int id,
    String subcategoria,
    String descripcion,
    float cantidadSolicitada,
    TipoPeriodo tipoPeriodo,
    LocalDate inicioPeriodo
) implements NecesidadDto {}
