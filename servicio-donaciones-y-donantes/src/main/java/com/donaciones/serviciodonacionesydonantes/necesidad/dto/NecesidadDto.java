package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import java.util.UUID;
public interface NecesidadDto {
    UUID id();
    String subcategoria();

    record NecesidadRecurrenteDto(UUID id, String subcategoria) implements NecesidadDto {}

    record NecesidadExtraordinariaDto(UUID id, String subcategoria) implements NecesidadDto {}
}
