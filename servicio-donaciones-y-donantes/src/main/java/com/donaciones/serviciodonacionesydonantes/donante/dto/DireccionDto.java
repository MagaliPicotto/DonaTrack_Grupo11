package com.donaciones.serviciodonacionesydonantes.donante.dto;

import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

import io.swagger.v3.oas.annotations.media.Schema;

public record DireccionDto(
    @Schema(example = "Av. Corrientes")
    String calle,
    @Schema(example = "1234")
    Integer numero,
    @Schema(example = "CABA")
    String ciudad,
    @Schema(example = "Buenos Aires")
    String provincia,
    @Schema(example = "Argentina")
    String pais,
    @Schema(example = "3A")
    String departamento,
    @Schema(example = "C1043")
    String codigoPostal
) {

    public static DireccionDto de(Direccion direccion) {
        if (direccion == null) {
            return null;
        }
        return new DireccionDto(
            direccion.getCalle(),
            direccion.getNumero(),
            direccion.getCiudad(),
            direccion.getProvincia(),
            direccion.getPais(),
            direccion.getDepartamento(),
            direccion.getCodigoPostal());
    }
}
