package com.donatrack.cliente.web;

import static com.donatrack.cliente.SeguridadDePrueba.como;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.donatrack.cliente.SeguridadDePrueba;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.web.donante.DonanteApi;
import com.donatrack.cliente.web.donante.DonanteApi.Incentivos;
import com.donatrack.cliente.web.donante.DonanteApi.Insignia;
import com.donatrack.cliente.web.donante.DonanteApi.Mision;
import com.donatrack.cliente.web.donante.DonanteApi.Posicion;
import com.donatrack.cliente.web.donante.DonanteApi.Ranking;
import com.donatrack.cliente.web.donante.DonanteIncentivosController;
import com.donatrack.cliente.web.donante.DonanteInicioController;
import com.donatrack.cliente.web.donante.DonantePerfilController;

/** Inicio, incentivos (R7: categoría, misiones, insignias, ranking y visibilidad) y perfil del donante. */
@WebMvcTest(controllers = {DonanteInicioController.class, DonanteIncentivosController.class, DonantePerfilController.class,
        com.donatrack.cliente.web.donante.DonanteImpactoController.class})
@Import({ThymeleafAutoConfiguration.class, SeguridadDePrueba.class})
class DonanteAreaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DonanteApi api;

    @BeforeEach
    void datos() {
        when(api.donaciones(null, null, null)).thenReturn(List.of());
        when(api.incentivos()).thenReturn(new Incentivos("Colaborador", true,
                new Mision("Doná 3 veces", "Doná 3 veces en el mes", 1, 3, "Donante constante"),
                List.of(new Insignia("Hábil donador", "Primera donación", "check-circle", "success")),
                List.of(new Insignia("Corazón constante", "Doná 6 meses seguidos", "lock", "neutral")),
                List.of()));
        when(api.ranking()).thenReturn(new Ranking("noviembre 2026", 2, List.of(
                new Posicion(1, "Arcos Plateados S.A.", 18, false),
                new Posicion(2, "Ana Pérez", 12, true),
                new Posicion(3, "Luis Gómez", 9, false))));
        when(api.esPersonaHumana()).thenReturn(true);
        when(api.analitica()).thenReturn(new DonanteApi.Analitica(12, 58, 3, 4));
        when(api.evolucion(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("mes")))
                .thenReturn(List.of(
                        new DonanteApi.PeriodoImpacto("2026-10", 2, 14, 1),
                        new DonanteApi.PeriodoImpacto("2026-11", 3, 20, 2),
                        new DonanteApi.PeriodoImpacto("2026-12", 1, 5, 1)));
        when(api.evolucion(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("semana")))
                .thenReturn(List.of(
                        new DonanteApi.PeriodoImpacto("2026-11-16 al 2026-11-22", 2, 80, 1),
                        new DonanteApi.PeriodoImpacto("2026-11-23 al 2026-11-29", 1, 28, 1),
                        new DonanteApi.PeriodoImpacto("2026-11-30 al 2026-12-06", 0, 0, 0)));
    }

    private ResultActions pagina(String url) throws Exception {
        return mockMvc.perform(get(url).with(como("DONANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString(" th:"))));
    }

    @Test
    void inicioConLaGuiaDePrimerosPasos() throws Exception {
        pagina("/donante")
                .andExpect(content().string(containsString("Cómo funciona DonaTrack")))
                .andExpect(content().string(containsString("data-dt-guia=\"donante\"")));
    }

    @Test
    void incentivosConCategoriaMisionInsigniasYRanking() throws Exception {
        pagina("/donante/incentivos")
                .andExpect(content().string(containsString("Colaborador")))
                .andExpect(content().string(containsString("Donante constante")))
                .andExpect(content().string(containsString("Hábil donador")))
                .andExpect(content().string(containsString("Bloqueada")))
                .andExpect(content().string(containsString("Puesto #2")))
                .andExpect(content().string(containsString("Top 3 de noviembre 2026")))
                .andExpect(content().string(containsString("aria-current=\"true\"")))
                .andExpect(content().string(containsString("aria-checked=\"true\"")))
                .andExpect(content().string(not(containsString("puntos"))));
    }

    @Test
    void sinRankingNiPuesto() throws Exception {
        when(api.ranking()).thenReturn(new Ranking("noviembre 2026", null, List.of()));
        pagina("/donante/incentivos")
                .andExpect(content().string(containsString("Sin puesto")))
                .andExpect(content().string(containsString("Todavía no hay ranking para ese mes.")));
    }

    @Test
    void sinPerfilDeIncentivosLaPantallaAbreYExplicaQuePasa() throws Exception {
        // Antes, el 404 de incentivos devolvía al donante a la página anterior con un error.
        when(api.incentivos()).thenReturn(Incentivos.SIN_PERFIL);
        pagina("/donante/incentivos")
                .andExpect(content().string(containsString("Tu perfil de incentivos todavía no está listo.")))
                .andExpect(content().string(containsString("Top 3 de noviembre 2026")))
                .andExpect(content().string(not(containsString("Misión actual"))))
                .andExpect(content().string(not(containsString("/donante/incentivos/visibilidad"))));
    }

    @Test
    void lasInsigniasSonSoloDePersonasHumanas() throws Exception {
        when(api.esPersonaHumana()).thenReturn(false);
        pagina("/donante/incentivos")
                .andExpect(content().string(not(containsString("/donante/incentivos/visibilidad"))));
    }

    @Test
    void cambiarLaVisibilidadDeLasInsignias() throws Exception {
        mockMvc.perform(post("/donante/incentivos/visibilidad").with(como("DONANTE")).param("visibles", "false"))
                .andExpect(redirectedUrl("/donante/incentivos"))
                .andExpect(flash().attribute("avisoTitulo", "Ocultaste tus insignias."));
        verify(api).cambiarVisibilidadInsignias(false);

        doThrow(new ConexionException("incentivos", 500, "Falló", null)).when(api).cambiarVisibilidadInsignias(true);
        mockMvc.perform(post("/donante/incentivos/visibilidad").with(como("DONANTE")).param("visibles", "true"))
                .andExpect(flash().attribute("avisoTono", "danger"));
    }

    @Test
    void perfilConTotalesEvolucionComparacionOrganizacionesEInsignias() throws Exception {
        when(api.donaciones(null, null, null)).thenReturn(List.of(
                donacionA("Comedor Norte"), donacionA("Comedor Norte"), donacionA("Hogar Sur")));
        pagina("/donante/perfil")
                .andExpect(content().string(containsString("Donaciones realizadas")))
                .andExpect(content().string(containsString("58")))
                .andExpect(content().string(containsString("#4")))
                .andExpect(content().string(containsString("Noviembre 2026")))
                .andExpect(content().string(containsString("Diciembre respecto de noviembre")))
                .andExpect(content().string(containsString("Comedor Norte")))
                .andExpect(content().string(containsString("2 donaciones")))
                .andExpect(content().string(containsString("Hábil donador")));
    }

    @Test
    void perfilSinDatosTodaviaNoRompe() throws Exception {
        when(api.analitica()).thenReturn(DonanteApi.Analitica.VACIA);
        when(api.evolucion(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());
        when(api.incentivos()).thenReturn(Incentivos.SIN_PERFIL);
        pagina("/donante/perfil")
                .andExpect(content().string(containsString("Todavía no figurás en el ranking.")))
                .andExpect(content().string(containsString("Todavía no hay datos para comparar.")))
                .andExpect(content().string(containsString("Cuando tus donaciones se asignen")));
    }

    @Test
    void impactoPorMesConBienesDonados() throws Exception {
        pagina("/donante/impacto")
                .andExpect(content().string(containsString("Bienes donados en los últimos 6 meses")))
                .andExpect(content().string(containsString("Noviembre 2026")))
                .andExpect(content().string(containsString("20 bienes · 3 donaciones")))
                .andExpect(content().string(containsString("Organizaciones ayudadas")))
                .andExpect(content().string(not(containsString(" kg"))));
    }

    @Test
    void impactoPorSemanaComparaLaPasadaConEstaPorDefectoYLasQueSeElijan() throws Exception {
        pagina("/donante/impacto?vista=semana")
                .andExpect(content().string(containsString("Comparar semanas")))
                .andExpect(content().string(containsString("16 al 22 nov")))
                .andExpect(content().string(containsString("30 nov al 6 dic")))
                .andExpect(content().string(containsString("−28 bienes (−100%)")));
        pagina("/donante/impacto?vista=semana&base=2026-11-16 al 2026-11-22&comparar=2026-11-23 al 2026-11-29")
                .andExpect(content().string(containsString("80 → 28")))
                .andExpect(content().string(containsString("−52 bienes (−65%)")));
    }

    @Test
    void impactoSinDatosMuestraElEstadoVacio() throws Exception {
        when(api.evolucion(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of());
        pagina("/donante/impacto")
                .andExpect(content().string(containsString("Todavía no hay datos para mostrar")));
    }

    private static DonanteApi.Donacion donacionA(String entidad) {
        return new DonanteApi.Donacion("id", "D-1", "Arroz", "Alimentos", "Arroz", "01/12/2026", "entregada", "Entregada",
                "success", entidad, "1", "kg", List.of(), java.time.LocalDate.of(2026, 12, 1));
    }
}
