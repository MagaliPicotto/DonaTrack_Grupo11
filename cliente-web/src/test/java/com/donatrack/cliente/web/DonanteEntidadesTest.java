package com.donatrack.cliente.web;

import static com.donatrack.cliente.SeguridadDePrueba.como;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.donatrack.cliente.SeguridadDePrueba;
import com.donatrack.cliente.publico.api.mock.EntidadesPublicasApiMock;
import com.donatrack.cliente.web.donante.DonanteEntidadesController;

/** Entidades vistas desde el área del donante: no lo saca a la página pública, mantiene su barra y sus migas. */
@WebMvcTest(controllers = DonanteEntidadesController.class)
@Import({ThymeleafAutoConfiguration.class, SeguridadDePrueba.class, EntidadesPublicasApiMock.class})
class DonanteEntidadesTest {

    private static final String ESCUELA_RURAL = "6f1c2a10-1d4e-4c51-9a10-000000000010";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void elListadoQuedaDentroDelAreaDelDonante() throws Exception {
        mockMvc.perform(get("/donante/entidades").with(como("DONANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Entidades beneficiarias")))
                // Barra del donante con "Entidades" marcada y apuntando a su área, no al sitio público.
                .andExpect(content().string(containsString("href=\"/donante/entidades\"")))
                .andExpect(content().string(containsString("aria-current=\"page\"")))
                .andExpect(content().string(containsString("href=\"/donante/incentivos\"")))
                .andExpect(content().string(containsString("/donante/entidades/" + ESCUELA_RURAL)))
                .andExpect(content().string(not(containsString("href=\"/entidades/" + ESCUELA_RURAL))))
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString(" th:"))));
    }

    @Test
    void buscaPorNombreOCiudad() throws Exception {
        mockMvc.perform(get("/donante/entidades").param("q", "zzz").with(como("DONANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No encontramos entidades para «zzz»")));
    }

    @Test
    void elDetalleMuestraNecesidadesYMigasDelArea() throws Exception {
        mockMvc.perform(get("/donante/entidades/" + ESCUELA_RURAL).with(como("DONANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Escuela Rural N°10")))
                .andExpect(content().string(containsString("Necesidades vigentes (3)")))
                .andExpect(content().string(containsString("href=\"/donante/donaciones\"")))
                .andExpect(content().string(not(containsString("Crear mi cuenta de donante"))));
        mockMvc.perform(get("/donante/entidades/00000000-0000-4000-8000-000000000000").with(como("DONANTE")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/donante/entidades/no-es-un-id").with(como("DONANTE")))
                .andExpect(status().isNotFound());
    }

    @Test
    void laBarraTieneElBotonALaPaginaPrincipal() throws Exception {
        mockMvc.perform(get("/donante/entidades").with(como("DONANTE")))
                .andExpect(content().string(containsString("aria-label=\"Ir a la página principal de DonaTrack\"")))
                .andExpect(content().string(containsString("Página principal")));
    }

    @Test
    void soloParaDonantes() throws Exception {
        mockMvc.perform(get("/donante/entidades").with(como("ENTIDAD_BENEFICIARIA"))).andExpect(status().isForbidden());
    }
}
