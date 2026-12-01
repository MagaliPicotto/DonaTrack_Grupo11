package com.donatrack.cliente.web;

import org.springframework.context.annotation.Import;
import com.donatrack.cliente.publico.api.mock.DonacionesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.EntidadesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.RankingPublicoApiMock;
import static com.donatrack.cliente.SeguridadDePrueba.como;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Pantallas de los bocetos que todavía muestran datos de ejemplo (notificaciones, impacto, chofer) y el admin. */
@SpringBootTest
@Import({DonacionesPublicasApiMock.class, RankingPublicoApiMock.class, EntidadesPublicasApiMock.class,
        com.donatrack.cliente.web.admin.AdminApiDePrueba.class})
@AutoConfigureMockMvc
class BocetosFaltantesTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions pagina(MockHttpServletRequestBuilder pedido) throws Exception {
        return mockMvc.perform(pedido)
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(" th:"))))
                .andExpect(content().string(not(containsString("${"))));
    }

    // ------------------------------------------------------------ donante

    @Test
    void donanteNotificaciones() throws Exception {
        pagina(get("/donante/notificaciones").with(como("DONANTE")))
                .andExpect(content().string(containsString("Tu donación DT-2026-033 está en traslado")))
                .andExpect(content().string(containsString("dt-badge dt-badge--solid dt-badge--success")))
                .andExpect(content().string(containsString("href=\"/donante/notificaciones\"")));
    }

    @Test
    void donanteImpactoPorMesYPorSemanaConComparacion() throws Exception {
        pagina(get("/donante/impacto").with(como("DONANTE")))
                .andExpect(content().string(containsString("Kilos donados por mes")))
                .andExpect(content().string(containsString("271 kg")));
        pagina(get("/donante/impacto").with(como("DONANTE")).param("vista", "semana").param("base", "S42").param("comparar", "S46"))
                .andExpect(content().string(containsString("Comparar semanas")))
                .andExpect(content().string(containsString("80 kg → 28 kg")))
                .andExpect(content().string(containsString("−52 kg (−65%)")));
    }

    // ------------------------------------------------------------ entidad

    @Test
    void entidadNotificaciones() throws Exception {
        pagina(get("/entidad/notificaciones").with(como("ENTIDAD_BENEFICIARIA")))
                .andExpect(content().string(containsString("La donación DT-2026-033 está en camino")));
    }

    // ------------------------------------------------------------ chofer

    @Test
    void choferIniciaRutaMarcaEntregasYFinaliza() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        pagina(get("/chofer").with(como("CHOFER")).session(sesion))
                .andExpect(content().string(containsString("Ruta RUT-118")))
                .andExpect(content().string(containsString("Programada")));
        pagina(get("/chofer/hoja-de-ruta").with(como("CHOFER")).session(sesion))
                .andExpect(content().string(containsString("Iniciar ruta")))
                .andExpect(content().string(containsString("disabled=\"disabled\"")));
        mockMvc.perform(post("/chofer/hoja-de-ruta/paradas/1/entregada").with(como("CHOFER")).session(sesion))
                .andExpect(flash().attribute("avisoTitulo", "Primero iniciá la ruta."));
        mockMvc.perform(post("/chofer/hoja-de-ruta/iniciar").with(como("CHOFER")).session(sesion))
                .andExpect(flash().attribute("avisoTitulo", "Ruta RUT-118 iniciada."));
        mockMvc.perform(post("/chofer/hoja-de-ruta/finalizar").with(como("CHOFER")).session(sesion))
                .andExpect(flash().attribute("avisoTono", "warning"));
        mockMvc.perform(post("/chofer/hoja-de-ruta/paradas/1/entregada").with(como("CHOFER")).session(sesion));
        mockMvc.perform(post("/chofer/hoja-de-ruta/paradas/2/entregada").with(como("CHOFER")).session(sesion));
        pagina(get("/chofer/hoja-de-ruta").with(como("CHOFER")).session(sesion))
                .andExpect(content().string(containsString("Finalizar ruta")));
        mockMvc.perform(post("/chofer/hoja-de-ruta/finalizar").with(como("CHOFER")).session(sesion))
                .andExpect(flash().attribute("avisoTitulo", "Ruta RUT-118 finalizada."));
        pagina(get("/chofer/hoja-de-ruta").with(como("CHOFER")).session(sesion))
                .andExpect(content().string(containsString("Ruta finalizada.")));
    }

    // ------------------------------------------------------------ admin

    @Test
    void adminRutasDelDia() throws Exception {
        pagina(get("/admin/rutas").with(como("ADMIN")))
                .andExpect(content().string(containsString("AB123CD")))
                .andExpect(content().string(not(containsString("/chofer"))));
        pagina(get("/admin/camiones").with(como("ADMIN"))).andExpect(content().string(containsString("href=\"/admin/rutas\"")));
    }

    @Test
    void adminCategoriasAltaYDuplicados() throws Exception {
        pagina(get("/admin/categorias").with(como("ADMIN")))
                .andExpect(content().string(containsString("Catálogo de categorías")))
                .andExpect(content().string(containsString("Arroz")))
                .andExpect(content().string(not(containsString("Quitar la subcategoría"))));
        mockMvc.perform(post("/admin/categorias").with(como("ADMIN")).param("categoria", "Útiles escolares").param("subcategoria", "Cuadernos"))
                .andExpect(flash().attribute("avisoTitulo", "Categoría «Útiles escolares» agregada."));
        mockMvc.perform(post("/admin/categorias").with(como("ADMIN")).param("categoria", "alimentos"))
                .andExpect(flash().attribute("avisoTono", "danger"));
        mockMvc.perform(post("/admin/categorias/Alimentos/subcategorias").with(como("ADMIN")).param("subcategoria", "Legumbres"))
                .andExpect(flash().attribute("avisoTono", "success"));
    }

}
