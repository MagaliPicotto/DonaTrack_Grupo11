package com.donatrack.incentivos.ranking.dto;

public record PosicionRankingResponse(
    String tipoDocumento,
    String documento,
    int posicion,
    int misionesCompletadas
) {
}
