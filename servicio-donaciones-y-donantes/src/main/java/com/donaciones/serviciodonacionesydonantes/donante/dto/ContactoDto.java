package com.donaciones.serviciodonacionesydonantes.donante.dto;

public record ContactoDto(
    String tipo, 
    String detalle,
    Boolean esPredeterminado
) {}