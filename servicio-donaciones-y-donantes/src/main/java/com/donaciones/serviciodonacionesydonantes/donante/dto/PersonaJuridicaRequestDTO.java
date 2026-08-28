package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

public record PersonaJuridicaRequestDTO(
    @Schema(example = "Alimentos del Sur S.A.")
    String razonSocial,
    List<PersonaHumanaRequestDTO> representantes,
    @Schema(example = "EMPRESA", allowableValues = {"GUBERNAMENTAL", "ONG", "EMPRESA", "INSTITUCION"})
    String tipoJuridico,
    @Schema(example = "Alimentación")
    String rubro
) {}
