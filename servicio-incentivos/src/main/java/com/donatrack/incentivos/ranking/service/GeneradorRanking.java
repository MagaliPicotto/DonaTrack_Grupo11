package com.donatrack.incentivos.ranking.service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.ranking.dominio.PosicionRanking;
import com.donatrack.incentivos.ranking.dominio.RankingMes;

@Service
public class GeneradorRanking {

    private static final Logger log = LoggerFactory.getLogger(GeneradorRanking.class);

    private final GestorRanking gestorRanking;
    private final GestorPerfilesIncentivoService gestorPerfiles;

    public GeneradorRanking(GestorRanking gestorRanking, GestorPerfilesIncentivoService gestorPerfiles) {
        this.gestorRanking = gestorRanking;
        this.gestorPerfiles = gestorPerfiles;
    }

    @Scheduled(cron = "0 5 0 1 * *")
    public void generarRankingPeriodico() {
        YearMonth mesCerrado = YearMonth.now().minusMonths(1);
        long inicio = System.currentTimeMillis();
        log.info("Inicio de la generación periódica del ranking de {}", mesCerrado);
        RankingMes ranking = generarRankingMensual(mesCerrado.getMonthValue(), mesCerrado.getYear());
        int posiciones = ranking == null || ranking.getPosiciones() == null ? 0 : ranking.getPosiciones().size();
        log.info("Fin de la generación periódica del ranking de {}: {} posiciones, {} ms",
            mesCerrado, posiciones, System.currentTimeMillis() - inicio);
    }

    public RankingMes generarRankingMensual(int mes, int anio) {
        List<PerfilIncentivo> perfilesOrdenados = gestorPerfiles.getPerfilesIncentivos().stream()
            .sorted(Comparator
                .comparingInt((PerfilIncentivo perfil) -> perfil.obtenerCantidadMisionesCompletadasDelMes(mes, anio))
                .reversed()
                .thenComparing(PerfilIncentivo::getIdPersona))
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
        return gestorRanking.agregarRankingMensual(rankingMes);
    }
}
