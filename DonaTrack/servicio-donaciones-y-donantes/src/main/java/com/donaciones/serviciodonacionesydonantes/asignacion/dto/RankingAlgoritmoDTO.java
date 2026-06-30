package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.util.List;

public record RankingAlgoritmoDTO(
    String algoritmo,
    List<EntidadBeneficiariaDTO> entidades
) {}