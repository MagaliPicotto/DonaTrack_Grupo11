package com.donatrack.incentivos.ranking.dto;

import java.util.List;

public record RankingMesResponse(
    int mes,
    int anio,
    List<PosicionRankingResponse> posiciones
) {
}
