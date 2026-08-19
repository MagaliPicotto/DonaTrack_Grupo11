package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

public record NecesidadExtraordinariaDto(
    int idSubcategoria,
    String descripcion,
    float cantidadSolicitada,
    String situacion
) implements NecesidadDto {}