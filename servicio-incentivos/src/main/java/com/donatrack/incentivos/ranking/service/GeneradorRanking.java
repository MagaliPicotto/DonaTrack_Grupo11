package com.donatrack.incentivos.ranking.service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.ranking.dominio.PosicionRanking;
import com.donatrack.incentivos.ranking.dominio.RankingMes;

@Service
public class GeneradorRanking {

    private final GestorRanking gestorRanking;
    private final GestorPerfilesIncentivoService gestorPerfiles;

    public GeneradorRanking(GestorRanking gestorRanking, GestorPerfilesIncentivoService gestorPerfiles) {
        this.gestorRanking = gestorRanking;
        this.gestorPerfiles = gestorPerfiles;
    }

    @Scheduled(cron = "0 5 0 1 * *")
    public void generarRankingPeriodico() {
        YearMonth mesCerrado = YearMonth.now().minusMonths(1);
        generarRankingMensual(mesCerrado.getMonthValue(), mesCerrado.getYear());
    }

    public RankingMes generarRankingMensual(int mes, int anio) {
        List<PerfilIncentivo> perfilesOrdenados = gestorPerfiles.getPerfilesIncentivos().stream()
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
        gestorRanking.agregarRankingMensual(rankingMes);

        return rankingMes;
    }
}
