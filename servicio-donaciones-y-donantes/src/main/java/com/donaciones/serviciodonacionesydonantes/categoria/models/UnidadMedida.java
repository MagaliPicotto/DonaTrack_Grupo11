package com.donaciones.serviciodonacionesydonantes.categoria.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = "LITRO")
public enum UnidadMedida {
    KILOGRAMO,
    GRAMO,
    LITRO,
    MILILITRO,
    METRO,
    CENTIMETRO,
    UNIDAD
}
