package com.donaciones.serviciodonacionesydonantes.dto.asignacionDto;

import java.util.List;

public record RankingAlgoritmoDTO(
    String algoritmo,
    List<EntidadBeneficiariaDTO> entidades
) {}