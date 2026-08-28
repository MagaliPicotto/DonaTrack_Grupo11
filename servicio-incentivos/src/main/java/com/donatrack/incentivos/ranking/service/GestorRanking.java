package com.donatrack.incentivos.ranking.service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.ranking.dominio.RankingMes;

@Service
public class GestorRanking {

    private final List<RankingMes> rankings = new ArrayList<>();
    private GeneradorRanking generadorRanking;

    public GestorRanking(@Lazy GeneradorRanking generadorRanking) {
        this.generadorRanking = generadorRanking;
    }

    // Publico solo para resolver la dependencia circular en tests que instancian
    // las clases a mano (sin el contenedor de Spring, que la resuelve via @Lazy).
    public void setGeneradorRanking(GeneradorRanking generadorRanking) {
        this.generadorRanking = generadorRanking;
    }

    public void agregarRankingMensual(RankingMes rankingMes) {
        rankings.removeIf(ranking -> ranking.getMes() == rankingMes.getMes() && ranking.getAnio() == rankingMes.getAnio());
        rankings.add(rankingMes);
    }

    public RankingMes obtenerRanking(int mes, int anio, int cantidadPosiciones) {
        RankingMes rankingMes = buscarRanking(mes, anio);
        if (rankingMes == null) {
            rankingMes = generadorRanking.generarRankingMensual(mes, anio);
        }

        return new RankingMes(mes, anio, rankingMes.obtenerPosiciones(cantidadPosiciones));
    }

    public Integer obtenerPosicionRankingActual(Documento documento) {
        YearMonth periodoActual = YearMonth.now();
        RankingMes rankingMes = buscarRanking(periodoActual.getMonthValue(), periodoActual.getYear());
        if (rankingMes == null) {
            rankingMes = generadorRanking.generarRankingMensual(periodoActual.getMonthValue(), periodoActual.getYear());
        }
        return rankingMes.obtenerNumeroRanking(documento);
    }

    private RankingMes buscarRanking(int mes, int anio) {
        return rankings.stream()
            .filter(ranking -> ranking.getMes() == mes && ranking.getAnio() == anio)
            .findFirst()
            .orElse(null);
    }
}
