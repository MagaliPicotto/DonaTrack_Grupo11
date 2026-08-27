package com.donaciones.serviciodonacionesydonantes.persona.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = "MAIL")
public enum TipoContacto {
    WHATSAPP,
    SMS,
    MAIL,
}
