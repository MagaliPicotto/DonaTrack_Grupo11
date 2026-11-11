package com.donatrack.incentivos.ranking.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.config.SoloAdminOServicio;
import com.donatrack.incentivos.ranking.dominio.PosicionRanking;
import com.donatrack.incentivos.ranking.dominio.RankingMes;
import com.donatrack.incentivos.ranking.dto.PosicionRankingResponse;
import com.donatrack.incentivos.ranking.dto.RankingMesResponse;
import com.donatrack.incentivos.ranking.service.GeneradorRanking;
import com.donatrack.incentivos.ranking.service.GestorRanking;

@RestController
@RequestMapping("/ranking")
public class RankingController {

    private final GestorRanking gestorRanking;
    private final GeneradorRanking generadorRanking;

    public RankingController(GestorRanking gestorRanking, GeneradorRanking generadorRanking) {
        this.gestorRanking = gestorRanking;
        this.generadorRanking = generadorRanking;
    }

    @SoloAdminOServicio
    @GetMapping
    public RankingMesResponse getRanking(
        @RequestParam int mes,
        @RequestParam int anio,
        @RequestParam(defaultValue = "3") int cantidadPosiciones
    ) {
        return construirRespuestaRanking(gestorRanking.obtenerRanking(mes, anio, cantidadPosiciones));
    }

    @SoloAdminOServicio
    @PostMapping("/generar-periodico")
    public ResponseEntity<Void> generarRankingPeriodico() {
        generadorRanking.generarRankingPeriodico();
        return ResponseEntity.ok().build();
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
            posicionRanking.getPerfilIncentivo().getIdPersona(),
            posicionRanking.getPosicion(),
            posicionRanking.getMisionesCompletadas()
        );
    }
}

