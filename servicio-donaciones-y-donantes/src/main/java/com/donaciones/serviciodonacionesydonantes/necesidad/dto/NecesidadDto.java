package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

public interface NecesidadDto {
    int id();
    String subcategoria();

    record NecesidadRecurrenteDto(int id, String subcategoria) implements NecesidadDto {}

    record NecesidadExtraordinariaDto(int id, String subcategoria) implements NecesidadDto {}
}
