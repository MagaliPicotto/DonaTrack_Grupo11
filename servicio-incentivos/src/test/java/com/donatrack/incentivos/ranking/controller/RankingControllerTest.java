package com.donatrack.incentivos.ranking.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.excepciones.NoEncontradoException;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisionesDePrueba;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.repository.PerfilIncentivoRepositoryEnMemoria;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.ranking.dominio.PosicionRanking;
import com.donatrack.incentivos.ranking.dominio.RankingMes;
import com.donatrack.incentivos.ranking.dto.RankingMesResponse;
import com.donatrack.incentivos.ranking.repository.RankingMesRepositoryEnMemoria;
import com.donatrack.incentivos.ranking.service.GestorRanking;

class RankingControllerTest {

    private final GestorPerfilesIncentivoService perfiles =
        new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
    private final CategoriaDonante categoria = CatalogoMisionesDePrueba.crear().primeraCategoria();
    private final GestorRanking gestorRanking = new GestorRanking(new RankingMesRepositoryEnMemoria());

    @Test
    void posicionHumanaIncluyeNombreYCategoria() {
        UUID idPersona = new UUID(0, 1);
        guardarRanking(idPersona, 6, 2026, 1);
        RankingController controller = controller(id -> new PersonaDonante(id, "Ana", "Perez"));

        RankingMesResponse response = controller.getRanking(6, 2026, 3);

        assertEquals("Ana Perez", response.posiciones().get(0).nombre());
        assertEquals("COLABORADOR", response.posiciones().get(0).categoria());
        assertEquals(1, response.posiciones().get(0).posicion());
    }

    @Test
    void posicionJuridicaUsaRazonSocial() {
        UUID idPersona = new UUID(0, 2);
        guardarRanking(idPersona, 6, 2026, 1);
        RankingController controller = controller(
            id -> new PersonaDonante(id, null, null, "Alimentos del Sur S.A.", List.of())
        );

        RankingMesResponse response = controller.getRanking(6, 2026, 3);

        assertEquals("Alimentos del Sur S.A.", response.posiciones().get(0).nombre());
    }

    @Test
    void siDonacionesFallaElNombreQuedaVacio() {
        UUID idPersona = new UUID(0, 3);
        guardarRanking(idPersona, 6, 2026, 1);
        RankingController controller = controller(id -> {
            throw new IllegalStateException("donaciones no disponible");
        });

        RankingMesResponse response = controller.getRanking(6, 2026, 3);

        assertEquals("", response.posiciones().get(0).nombre());
        assertEquals("COLABORADOR", response.posiciones().get(0).categoria());
        assertEquals(idPersona, response.posiciones().get(0).idPersona());
    }

    @Test
    void mesNoPersistidoRespondeNoEncontradoSinCrearRanking() {
        RankingController controller = controller(id -> new PersonaDonante(id, "Ana", "Perez"));

        assertThrows(NoEncontradoException.class, () -> controller.getRanking(3, 2024, 3));
        assertEquals(List.of(), controller.listarRankings());
    }

    @Test
    void listarDevuelveLosRankingsPersistidosDelMasRecienteAlMasViejo() {
        guardarRanking(new UUID(0, 5), 3, 2025, 1);
        guardarRanking(new UUID(0, 6), 6, 2026, 2);
        RankingController controller = controller(id -> new PersonaDonante(id, "Ana", "Perez"));

        List<RankingMesResponse> rankings = controller.listarRankings();

        assertEquals(2, rankings.size());
        assertEquals(6, rankings.get(0).mes());
        assertEquals(2026, rankings.get(0).anio());
        assertEquals(2, rankings.get(0).posiciones().get(0).misionesCompletadas());
        assertEquals(3, rankings.get(1).mes());
        assertEquals(2025, rankings.get(1).anio());
        assertEquals(2, controller.listarRankings().size());
    }

    @Test
    void generarUnMesCerradoCuentaLasMisionesDeEseMes() {
        PerfilIncentivo perfil = perfiles.crearPerfilIncentivo(new UUID(0, 7), categoria, categoria.primeraMision());
        perfil.completarMisionActual(java.time.LocalDateTime.of(2026, 9, 15, 10, 0));
        perfiles.guardar(perfil);
        RankingController controller = new RankingController(gestorRanking,
            new com.donatrack.incentivos.ranking.service.GeneradorRanking(gestorRanking, perfiles), null);

        assertEquals(200, controller.generarRankingPeriodico(9, 2026).getStatusCode().value());

        RankingMes septiembre = gestorRanking.obtenerRanking(9, 2026, 3);
        assertEquals(1, septiembre.getPosiciones().get(0).getMisionesCompletadas());
    }

    @Test
    void generarElMesEnCursoOIncompletoEsPedidoInvalido() {
        RankingController controller = new RankingController(gestorRanking, null, null);
        java.time.YearMonth actual = java.time.YearMonth.now();

        assertEquals(400, controller.generarRankingPeriodico(actual.getMonthValue(), actual.getYear()).getStatusCode().value());
        assertEquals(400, controller.generarRankingPeriodico(9, null).getStatusCode().value());
    }

    private void guardarRanking(UUID idPersona, int mes, int anio, int misionesCompletadas) {
        PerfilIncentivo perfil = perfiles.crearPerfilIncentivo(idPersona, categoria, categoria.primeraMision());
        gestorRanking.agregarRankingMensual(new RankingMes(
            mes,
            anio,
            List.of(new PosicionRanking(perfil, 1, misionesCompletadas))
        ));
    }

    private RankingController controller(Function<UUID, PersonaDonante> personas) {
        ClienteServicioDonaciones cliente = new ClienteServicioDonaciones() {
            @Override
            public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
                return new HistorialDonaciones(List.of());
            }

            @Override
            public PersonaDonante obtenerPersona(UUID idPersona) {
                return personas.apply(idPersona);
            }
        };
        return new RankingController(gestorRanking, null, cliente);
    }
}
