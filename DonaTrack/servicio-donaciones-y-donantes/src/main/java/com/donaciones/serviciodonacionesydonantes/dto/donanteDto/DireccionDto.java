package com.donaciones.serviciodonacionesydonantes.dto.donanteDto;

public record DireccionDto(
    String calle, int numero, String ciudad,
    String provincia, String pais, String departamento, String codigoPostal
) {}