package com.donatrack.cliente.publico.api.dto;

import java.util.UUID;

/** PosicionRankingResponse (incentivos: GET /ranking). */
public record PosicionRanking(UUID idPersona, String nombre, String categoria, int posicion, int misionesCompletadas) {
}
