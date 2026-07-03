package com.donaciones.serviciodonacionesydonantes.donante.dto;

public record CrearDonanteDTO(

    String tipoPersona,

    PersonaHumanaRequestDTO personaHumana,

    PersonaJuridicaRequestDTO personaJuridica,

    PersonaDto personaGenerica
) {}