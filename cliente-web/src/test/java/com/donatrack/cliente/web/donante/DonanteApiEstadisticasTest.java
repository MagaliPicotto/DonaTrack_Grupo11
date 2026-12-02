package com.donatrack.cliente.web.donante;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.donatrack.cliente.SeguridadDePrueba;
import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.ConexionIncentivos;
import com.donatrack.cliente.conexiones.FabricaClientes;
import com.donatrack.cliente.conexiones.ServidorDePrueba;
import com.donatrack.cliente.web.donante.DonanteApi.Analitica;
import com.donatrack.cliente.web.donante.DonanteApi.PeriodoImpacto;

/** Mi impacto y Mi perfil: estadísticas y evolución del donante en incentivos. */
class DonanteApiEstadisticasTest {

    private static final String JSON = "application/json";
    private static final String BASE = "/api/perfiles-incentivos/" + SeguridadDePrueba.ID_DONANTE + "/estadisticas";

    private ServidorDePrueba servidor;
    private DonanteApi api;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        FabricaClientes fabrica = new FabricaClientes(Duration.ofSeconds(5));
        api = new DonanteApi(new ConexionDonaciones(fabrica, servidor.url()), new ConexionIncentivos(fabrica, servidor.url()),
                new ConexionBroker(fabrica, servidor.url()));
        // El id del donante sale del usuario logueado.
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                SeguridadDePrueba.usuario("DONANTE"), null, List.of()));
    }

    @AfterEach
    void cerrar() {
        servidor.close();
        SecurityContextHolder.clearContext();
    }

    @Test
    void analiticaConTotalesYPosicion() {
        servidor.responder("GET", BASE, 200, JSON,
                "{\"totalDonaciones\":12,\"totalBienesDonados\":58,\"organizacionesAyudadas\":3,\"posicionRanking\":4}");

        Analitica a = api.analitica();

        assertEquals(new Analitica(12, 58, 3, 4), a);
    }

    @Test
    void sinPosicionEnElRankingVieneVacia() {
        servidor.responder("GET", BASE, 200, JSON,
                "{\"totalDonaciones\":1,\"totalBienesDonados\":2,\"organizacionesAyudadas\":1,\"posicionRanking\":null}");

        assertNull(api.analitica().posicion());
    }

    @Test
    void sinPerfilDeIncentivosTodoEnCero() {
        servidor.responder("GET", BASE, 404, JSON, "{}");
        servidor.responder("GET", BASE + "/evolucion", 404, JSON, "{}");

        assertSame(Analitica.VACIA, api.analitica());
        assertTrue(api.evolucion(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 2), "mes").isEmpty());
    }

    @Test
    void evolucionEnUnaSolaLlamadaConElRangoYLaAgrupacion() {
        servidor.responder("GET", BASE + "/evolucion", 200, JSON, "["
                + "{\"periodo\":\"2026-11\",\"cantidadDonaciones\":3,\"cantidadBienesDonados\":20,\"organizacionesAyudadas\":2},"
                + "{\"periodo\":\"2026-12\",\"cantidadDonaciones\":1,\"cantidadBienesDonados\":5,\"organizacionesAyudadas\":1}]");

        List<PeriodoImpacto> periodos = api.evolucion(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 2), "mes");

        assertEquals(List.of(new PeriodoImpacto("2026-11", 3, 20, 2), new PeriodoImpacto("2026-12", 1, 5, 1)), periodos);
        assertEquals(1, servidor.cantidad("GET", BASE + "/evolucion"));
        String consulta = servidor.ultima().consulta();
        assertTrue(consulta.contains("desde=2026-07-01") && consulta.contains("hasta=2026-12-02")
                && consulta.contains("agrupacion=mes"), consulta);
    }

    @Test
    void etiquetasDeLosPeriodos() {
        assertEquals("Noviembre 2026", DonanteImpactoController.etiquetaMes("2026-11"));
        assertEquals("16 al 22 nov", DonanteImpactoController.etiquetaSemana("2026-11-16 al 2026-11-22"));
        assertEquals("30 nov al 6 dic", DonanteImpactoController.etiquetaSemana("2026-11-30 al 2026-12-06"));
        // Si incentivos cambiara el formato, se muestra tal cual en lugar de romper la pantalla.
        assertEquals("otro formato", DonanteImpactoController.etiquetaSemana("otro formato"));
    }
}
