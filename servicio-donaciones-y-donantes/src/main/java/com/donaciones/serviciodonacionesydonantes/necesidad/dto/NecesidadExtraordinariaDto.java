package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

public record NecesidadExtraordinariaDto(
    int id,
    String subcategoria,
    String descripcion,
    float cantidadSolicitada,
    String situacion
) implements NecesidadDto {}