package com.donatrack.incentivos.ranking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.MisionCompletada;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.ranking.dominio.RankingMes;

class GestorRankingServiceTest {

    @Test
    void debeGenerarRankingOrdenadoPorMisionesCompletadas() {
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService();
        var categoriaInicial = catalogoMisiones.primeraCategoria();

        PerfilIncentivoDonante perfil1 = perfiles.crearPerfilIncentivo(1L, categoriaInicial, categoriaInicial.primeraMision());
        PerfilIncentivoDonante perfil2 = perfiles.crearPerfilIncentivo(2L, categoriaInicial, categoriaInicial.primeraMision());

        perfil1.setMisionesCompletadas(new ArrayList<>());
        perfil2.setMisionesCompletadas(new ArrayList<>());

        perfil1.getMisionesCompletadas().add(new MisionCompletada(
            perfil1.getMisionActual(),
            new Insignia("Insignia 1"),
            LocalDate.of(2026, 6, 10)
        ));
        perfil2.getMisionesCompletadas().add(new MisionCompletada(
            perfil2.getMisionActual(),
            new Insignia("Insignia 1"),
            LocalDate.of(2026, 6, 11)
        ));
        perfil2.getMisionesCompletadas().add(new MisionCompletada(
            perfil2.getMisionActual(),
            new Insignia("Insignia 2"),
            LocalDate.of(2026, 6, 12)
        ));

        GestorRankingService service = new GestorRankingService(perfiles);

        RankingMes ranking = service.generarRanking(6, 2026);

        assertEquals(2, ranking.getPosiciones().size());
        assertEquals(2L, ranking.getPosiciones().get(0).getPerfilIncentivoDonante().getIdDonante());
        assertEquals(1, ranking.getPosiciones().get(0).getPosicion());
        assertEquals(1L, ranking.getPosiciones().get(1).getPerfilIncentivoDonante().getIdDonante());
        assertEquals(2, ranking.getPosiciones().get(1).getPosicion());
    }
}
