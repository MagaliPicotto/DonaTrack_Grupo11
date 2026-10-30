package com.donatrack.incentivos.estadisticas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.estadisticas.dto.AnaliticaDonanteResponse;
import com.donatrack.incentivos.estadisticas.dto.ComparacionResponse;
import com.donatrack.incentivos.estadisticas.dto.EvolucionPeriodoResponse;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisionesDePrueba;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;
import com.donatrack.incentivos.perfil.repository.PerfilIncentivoRepositoryEnMemoria;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.ranking.repository.RankingMesRepositoryEnMemoria;
import com.donatrack.incentivos.ranking.service.GeneradorRanking;
import com.donatrack.incentivos.ranking.service.GestorRanking;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GestorEstadisticasDonantesTest {

    private final ClienteServicioDonaciones clienteDonaciones = (idPersona, desde, hasta) -> new HistorialDonaciones(List.of(
        new DonacionResumen("Ropa", 3, LocalDate.of(2026, 1, 10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
        new DonacionResumen("Alimentos", 2, LocalDate.of(2026, 1, 20), EstadoDonacion.EN_DEPOSITO, new Documento(TipoDocumento.CUIT, "11")),
        new DonacionResumen("Ropa", 5, LocalDate.of(2026, 2, 5), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
        new DonacionResumen("Utiles", 1, LocalDate.of(2026, 2, 18), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "12"))
    ));

    private final CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
    private final GestorPerfilesIncentivoService gestorPerfilesIncentivoService =
        new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
    private final GestorRanking gestorRanking = crearGestorRanking(gestorPerfilesIncentivoService);
    private final GestorEstadisticasDonantes service =
        new GestorEstadisticasDonantes(clienteDonaciones, gestorRanking);
    private final UUID idPersona = new UUID(0, 99);

    private static GestorRanking crearGestorRanking(GestorPerfilesIncentivoService perfiles) {
        GestorRanking gestorRanking = new GestorRanking(new RankingMesRepositoryEnMemoria(), null);
        GeneradorRanking generadorRanking = new GeneradorRanking(gestorRanking, perfiles);
        gestorRanking.setGeneradorRanking(generadorRanking);
        return gestorRanking;
    }

    GestorEstadisticasDonantesTest() {
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        gestorPerfilesIncentivoService.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());
    }

    @Test
    void debeCalcularAnaliticaGeneral() {
        AnaliticaDonanteResponse response = service.getEstadisticasDonante(idPersona);

        assertEquals(4, response.totalDonaciones());
        assertEquals(11, response.totalBienesDonados());
        assertEquals(3, response.organizacionesAyudadas());
        assertEquals(1, response.posicionRanking());
    }

    @Test
    void debeAgruparEvolucionPorMes() {
        List<EvolucionPeriodoResponse> response = service.getEvolucion(
            idPersona,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 2, 28),
            "mes"
        );

        assertEquals(2, response.size());
        assertEquals(new EvolucionPeriodoResponse("2026-01", 2, 5, 2), response.get(0));
        assertEquals(new EvolucionPeriodoResponse("2026-02", 2, 6, 2), response.get(1));
    }

    @Test
    void debeMostrarRangoEnEvolucionSemanal() {
        List<EvolucionPeriodoResponse> response = service.getEvolucion(
            idPersona,
            LocalDate.of(2026, 1, 8),
            LocalDate.of(2026, 1, 20),
            "semana"
        );

        assertEquals(3, response.size());
        assertEquals(new EvolucionPeriodoResponse("2026-01-08 al 2026-01-11", 1, 3, 1), response.get(0));
        assertEquals(new EvolucionPeriodoResponse("2026-01-12 al 2026-01-18", 0, 0, 0), response.get(1));
        assertEquals(new EvolucionPeriodoResponse("2026-01-19 al 2026-01-20", 1, 2, 1), response.get(2));
    }

    @Test
    void debeCompararDosMeses() {
        ComparacionResponse response = service.getComparacion(idPersona, "1", 2026, "2", 2026);

        assertEquals(2, response.donacionesMesBase());
        assertEquals(2, response.donacionesMesComparacion());
        assertEquals(5, response.bienesMesBase());
        assertEquals(6, response.bienesMesComparacion());
        assertEquals(2, response.organizacionesAyudadasMesBase());
        assertEquals(2, response.organizacionesAyudadasMesComparacion());
    }
}

