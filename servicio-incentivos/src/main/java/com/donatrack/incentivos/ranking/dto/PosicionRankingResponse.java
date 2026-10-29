package com.donatrack.incentivos.ranking.dto;

import java.util.UUID;

public record PosicionRankingResponse(
    UUID idPersona,
    int posicion,
    int misionesCompletadas
) {
}
