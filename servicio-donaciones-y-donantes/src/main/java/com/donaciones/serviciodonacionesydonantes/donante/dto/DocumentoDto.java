package com.donaciones.serviciodonacionesydonantes.donante.dto;

import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;

import io.swagger.v3.oas.annotations.media.Schema;

public record DocumentoDto(
    @Schema(example = "DNI", allowableValues = {"DNI", "CUIT", "PASAPORTE"})
    String tipo,
    @Schema(example = "40111222")
    String detalle
) {

    public static DocumentoDto de(Documento documento) {
        return documento == null ? null : new DocumentoDto(documento.getTipo().name(), documento.getDetalle());
    }
}
