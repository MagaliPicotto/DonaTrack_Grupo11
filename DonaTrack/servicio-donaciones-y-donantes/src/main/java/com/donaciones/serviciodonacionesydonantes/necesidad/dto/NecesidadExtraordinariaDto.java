package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

public record NecesidadExtraordinariaDto(
    int id,
    int idSubcategoria,
    String descripcion,
    float cantidadSolicitada,
    String situacion
) implements NecesidadDto {}