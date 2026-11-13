package com.donatrack.cliente.publico.api;

import java.util.List;

import com.donatrack.cliente.publico.api.dto.PosicionRanking;

/** Ranking público de donantes. */
public interface RankingPublicoApi {

    /** incentivos: GET /ranking (sin parámetros = mes actual), primeras 3 posiciones. */
    List<PosicionRanking> top3DelMes();

}
