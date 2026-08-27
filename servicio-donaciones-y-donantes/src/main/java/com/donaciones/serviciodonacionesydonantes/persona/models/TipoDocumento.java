package com.donaciones.serviciodonacionesydonantes.persona.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = "DNI")
public enum TipoDocumento {
    DNI,
    CUIT,
    PASAPORTE
}
