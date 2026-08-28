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
    UNIDAD;

    public boolean admiteCantidad(float cantidad) {
        return Float.isFinite(cantidad)
            && cantidad > 0
            && (this != UNIDAD || cantidad == Math.rint(cantidad));
    }
}
