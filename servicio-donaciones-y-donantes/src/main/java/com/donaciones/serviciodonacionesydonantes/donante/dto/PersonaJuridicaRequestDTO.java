package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.util.List;

public record PersonaJuridicaRequestDTO(
    String razonSocial,
    List<PersonaHumanaRequestDTO> representantes,
    String tipoJuridico,
    String rubro
) {}
