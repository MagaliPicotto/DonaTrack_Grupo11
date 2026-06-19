package com.donaciones.serviciodonacionesydonantes.dto.asignacionDto;

import java.util.List;

public record RankingResponseDTO(
    String descripcionDonacion,
    List<RankingAlgoritmoDTO> rankingsPorAlgoritmo,
    List<EntidadBeneficiariaDTO> entidadesEnComun   // intersección de ambos algoritmos
) {}