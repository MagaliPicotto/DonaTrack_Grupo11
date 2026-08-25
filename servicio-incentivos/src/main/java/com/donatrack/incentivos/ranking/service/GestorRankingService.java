package com.donatrack.incentivos.ranking.service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.ranking.dominio.PosicionRanking;
import com.donatrack.incentivos.ranking.dominio.RankingMes;

@Service
public class GestorRankingService {

    private final GestorPerfilesIncentivoService gestorPerfilesIncentivoService;
    private final List<RankingMes> rankings = new ArrayList<>();

    public GestorRankingService(GestorPerfilesIncentivoService gestorPerfilesIncentivoService) {
        this.gestorPerfilesIncentivoService = gestorPerfilesIncentivoService;
    }

    @Scheduled(cron = "0 5 0 1 * *")
    public void generarRankingMensualProgramado() {
        YearMonth mesCerrado = YearMonth.now().minusMonths(1);
        generarRanking(mesCerrado.getMonthValue(), mesCerrado.getYear());
    }

    public RankingMes generarRanking(int mes, int anio) {
        List<PerfilIncentivo> perfilesOrdenados = gestorPerfilesIncentivoService.getPerfilesIncentivos().stream()
            .sorted(Comparator
                .comparingInt((PerfilIncentivo perfil) -> perfil.obtenerCantidadMisionesCompletadasDelMes(mes, anio))
                .reversed()
                .thenComparing(perfil -> perfil.getDocumento().getTipo().name())
                .thenComparing(perfil -> perfil.getDocumento().getDetalle()))
            .toList();

        List<PosicionRanking> posiciones = new ArrayList<>();
        for (int i = 0; i < perfilesOrdenados.size(); i++) {
            PerfilIncentivo perfil = perfilesOrdenados.get(i);
            posiciones.add(new PosicionRanking(
                perfil,
                i + 1,
                perfil.obtenerCantidadMisionesCompletadasDelMes(mes, anio)
            ));
        }

        RankingMes rankingMes = new RankingMes(mes, anio, posiciones);
        guardarRanking(rankingMes);

        return rankingMes;
    }

    public RankingMes obtenerRanking(int mes, int anio, int cantidadPosiciones) {
        RankingMes rankingMes = buscarRanking(mes, anio);
        if (rankingMes == null) {
            rankingMes = generarRanking(mes, anio);
        }

        return new RankingMes(mes, anio, rankingMes.obtenerPosiciones(cantidadPosiciones));
    }

    public Integer obtenerPosicionRankingActual(Documento documento) {
        YearMonth periodoActual = YearMonth.now();
        RankingMes rankingMes = buscarRanking(periodoActual.getMonthValue(), periodoActual.getYear());
        if (rankingMes == null) {
            rankingMes = generarRanking(periodoActual.getMonthValue(), periodoActual.getYear());
        }
        return rankingMes.obtenerNumeroRanking(documento);
    }

    private RankingMes buscarRanking(int mes, int anio) {
        return rankings.stream()
            .filter(ranking -> ranking.getMes() == mes && ranking.getAnio() == anio)
            .findFirst()
            .orElse(null);
    }

    private void guardarRanking(RankingMes rankingMes) {
        rankings.removeIf(ranking -> ranking.getMes() == rankingMes.getMes() && ranking.getAnio() == rankingMes.getAnio());
        rankings.add(rankingMes);
    }
}

