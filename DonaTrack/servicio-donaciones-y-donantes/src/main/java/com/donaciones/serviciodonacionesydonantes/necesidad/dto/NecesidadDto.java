package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

public interface NecesidadDto {
    int id();
    int idSubcategoria();

    record NecesidadRecurrenteDto(int id, int idSubcategoria) implements NecesidadDto {}

    record NecesidadExtraordinariaDto(int id, int idSubcategoria) implements NecesidadDto {}
}
