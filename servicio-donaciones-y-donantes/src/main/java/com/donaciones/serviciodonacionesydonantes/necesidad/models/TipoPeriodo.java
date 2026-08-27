package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = "MENSUAL")
public enum TipoPeriodo {
    SEMANAL,
    MENSUAL,
    ANUAL
}
