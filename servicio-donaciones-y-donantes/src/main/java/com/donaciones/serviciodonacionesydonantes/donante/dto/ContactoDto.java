package com.donaciones.serviciodonacionesydonantes.donante.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record ContactoDto(
    @Schema(example = "MAIL", allowableValues = {"WHATSAPP", "SMS", "MAIL"})
    String tipo,
    @Schema(example = "ana.perez@mail.com")
    String detalle,
    @Schema(example = "true")
    Boolean esPredeterminado
) {}