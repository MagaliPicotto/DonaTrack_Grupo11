package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

/** Datos comunes para crear una necesidad; el id lo genera el servidor. */
public interface NecesidadDto {
    String subcategoria();
    String descripcion();
    float cantidadSolicitada();
}
