package com.donatrack.cliente.publico.api;

import java.util.List;

import com.donatrack.cliente.publico.api.dto.PosicionRanking;

/** Ranking público de donantes. */
public interface RankingPublicoApi {

    /** incentivos: GET /ranking?mes&anio&cantidadPosiciones=3 del mes anterior (el último ranking cerrado). */
    List<PosicionRanking> top3DelMesAnterior();

}
