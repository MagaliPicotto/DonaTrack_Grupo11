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
@WebMvcTest(controllers = {DonanteInicioController.class, DonanteIncentivosController.class, DonantePerfilController.class})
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
    void perfil() throws Exception {
        pagina("/donante/perfil")
                .andExpect(content().string(containsString("Donaciones realizadas")));
    }
}
