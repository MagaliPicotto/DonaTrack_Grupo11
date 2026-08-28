package com.donaciones.serviciodonacionesydonantes.persona.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = "ONG")
public enum TipoJuridico {
     GUBERNAMENTAL,
     ONG,
     EMPRESA,
     INSTITUCION
}