package com.donaciones.serviciodonacionesydonantes.persona.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = "FEMENINO")
public enum Genero {
    FEMENINO,
    MASCULINO,
    OTRO
}
