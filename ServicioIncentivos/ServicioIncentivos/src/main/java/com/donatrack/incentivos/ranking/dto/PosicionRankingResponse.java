package com.donatrack.incentivos.ranking.dto;

public record PosicionRankingResponse(
    Long idDonante,
    int posicion,
    int misionesCompletadas
) {
}
