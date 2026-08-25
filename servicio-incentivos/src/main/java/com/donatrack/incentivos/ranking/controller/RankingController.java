package com.donatrack.incentivos.ranking.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.ranking.dominio.PosicionRanking;
import com.donatrack.incentivos.ranking.dominio.RankingMes;
import com.donatrack.incentivos.ranking.dto.PosicionRankingResponse;
import com.donatrack.incentivos.ranking.dto.RankingMesResponse;
import com.donatrack.incentivos.ranking.service.GestorRankingService;

@RestController
@RequestMapping("/ranking")
public class RankingController {

    private final GestorRankingService gestorRankingService;

    public RankingController(GestorRankingService gestorRankingService) {
        this.gestorRankingService = gestorRankingService;
    }

    @GetMapping
    public RankingMesResponse getRanking(
        @RequestParam int mes,
        @RequestParam int anio,
        @RequestParam(defaultValue = "3") int cantidadPosiciones
    ) {
        return construirRespuestaRanking(gestorRankingService.obtenerRanking(mes, anio, cantidadPosiciones));
    }

    private RankingMesResponse construirRespuestaRanking(RankingMes rankingMes) {
        return new RankingMesResponse(
            rankingMes.getMes(),
            rankingMes.getAnio(),
            rankingMes.getPosiciones().stream().map(this::construirRespuestaPosicion).toList()
        );
    }

    private PosicionRankingResponse construirRespuestaPosicion(PosicionRanking posicionRanking) {
        return new PosicionRankingResponse(
            posicionRanking.getPerfilIncentivo().getDocumento().getTipo().name(),
            posicionRanking.getPerfilIncentivo().getDocumento().getDetalle(),
            posicionRanking.getPosicion(),
            posicionRanking.getMisionesCompletadas()
        );
    }
}

