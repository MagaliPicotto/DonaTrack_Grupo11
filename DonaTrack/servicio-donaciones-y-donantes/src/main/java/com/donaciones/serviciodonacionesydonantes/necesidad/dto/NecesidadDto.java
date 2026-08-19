package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

public interface NecesidadDto {
    int idSubcategoria();

    record NecesidadRecurrenteDto(int idSubcategoria) implements NecesidadDto {}

    record NecesidadExtraordinariaDto(int idSubcategoria) implements NecesidadDto {}
}
