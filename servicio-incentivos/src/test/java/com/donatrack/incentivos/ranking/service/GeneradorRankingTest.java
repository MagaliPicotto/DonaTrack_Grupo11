package com.donatrack.incentivos.ranking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisionesDePrueba;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.ranking.dominio.RankingMes;

class GeneradorRankingTest {

    @Test
    void debeGenerarRankingOrdenadoPorMisionesCompletadas() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService();
        var categoriaInicial = catalogoMisiones.primeraCategoria();

        PerfilIncentivo perfil1 = perfiles.crearPerfilIncentivo(new UUID(0, 1), categoriaInicial, categoriaInicial.primeraMision());
        PerfilIncentivo perfil2 = perfiles.crearPerfilIncentivo(new UUID(0, 2), categoriaInicial, categoriaInicial.primeraMision());

        perfil1.setMisionesCompletadas(new ArrayList<>());
        perfil2.setMisionesCompletadas(new ArrayList<>());

        perfil1.getMisionesCompletadas().add(new MisionAsignada(
            perfil1.getMisionActual().getMision(),
            0,
            LocalDate.of(2026, 6, 10)
        ));
        perfil2.getMisionesCompletadas().add(new MisionAsignada(
            perfil2.getMisionActual().getMision(),
            0,
            LocalDate.of(2026, 6, 11)
        ));
        perfil2.getMisionesCompletadas().add(new MisionAsignada(
            perfil2.getMisionActual().getMision(),
            0,
            LocalDate.of(2026, 6, 12)
        ));

        GestorRanking gestorRanking = new GestorRanking(null);
        GeneradorRanking generadorRanking = new GeneradorRanking(gestorRanking, perfiles);
        gestorRanking.setGeneradorRanking(generadorRanking);

        RankingMes ranking = generadorRanking.generarRankingMensual(6, 2026);

        assertEquals(2, ranking.getPosiciones().size());
        assertEquals(new UUID(0, 2), ranking.getPosiciones().get(0).getPerfilIncentivo().getIdPersona());
        assertEquals(1, ranking.getPosiciones().get(0).getPosicion());
        assertEquals(new UUID(0, 1), ranking.getPosiciones().get(1).getPerfilIncentivo().getIdPersona());
        assertEquals(2, ranking.getPosiciones().get(1).getPosicion());
    }
}
