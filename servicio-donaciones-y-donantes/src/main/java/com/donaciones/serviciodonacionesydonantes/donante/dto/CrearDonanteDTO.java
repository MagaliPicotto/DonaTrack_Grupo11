package com.donaciones.serviciodonacionesydonantes.donante.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record CrearDonanteDTO(

    @Schema(example = "HUMANA", allowableValues = {"HUMANA", "JURIDICA"})
    String tipoPersona,

    PersonaHumanaRequestDTO personaHumana,

    PersonaJuridicaRequestDTO personaJuridica,

    PersonaDto personaGenerica
) {}