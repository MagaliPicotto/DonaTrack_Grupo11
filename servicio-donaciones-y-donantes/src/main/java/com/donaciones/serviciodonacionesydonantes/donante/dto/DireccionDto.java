package com.donaciones.serviciodonacionesydonantes.donante.dto;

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
) {}

