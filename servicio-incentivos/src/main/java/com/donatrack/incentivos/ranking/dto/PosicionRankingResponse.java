package com.donatrack.incentivos.ranking.dto;

import java.util.UUID;

public record PosicionRankingResponse(
    UUID idPersona,
    String nombre,
    String categoria,
    int posicion,
    int misionesCompletadas
) {
}
