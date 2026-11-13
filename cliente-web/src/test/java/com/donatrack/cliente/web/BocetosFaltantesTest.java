package com.donatrack.cliente.web;

import org.springframework.context.annotation.Import;
import com.donatrack.cliente.publico.api.mock.DonacionesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.EntidadesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.RankingPublicoApiMock;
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

/** Pantallas de los bocetos que se agregaron después de la primera integración. */
@SpringBootTest
@Import({DonacionesPublicasApiMock.class, RankingPublicoApiMock.class, EntidadesPublicasApiMock.class})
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
        pagina(get("/donante/notificaciones"))
                .andExpect(content().string(containsString("Tu donación DT-2026-033 está en traslado")))
                .andExpect(content().string(containsString("dt-badge dt-badge--solid dt-badge--success")))
                .andExpect(content().string(containsString("href=\"/donante/notificaciones\"")));
    }

    @Test
    void donanteImpactoPorMesYPorSemanaConComparacion() throws Exception {
        pagina(get("/donante/impacto"))
                .andExpect(content().string(containsString("Kilos donados por mes")))
                .andExpect(content().string(containsString("271 kg")));
        pagina(get("/donante/impacto").param("vista", "semana").param("base", "S42").param("comparar", "S46"))
                .andExpect(content().string(containsString("Comparar semanas")))
                .andExpect(content().string(containsString("80 kg → 28 kg")))
                .andExpect(content().string(containsString("−52 kg (−65%)")));
    }

    @Test
    void donanteIncentivosConRankingTop3YVisibilidad() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        pagina(get("/donante/incentivos").session(sesion))
                .andExpect(content().string(containsString("Puesto #2")))
                .andExpect(content().string(containsString("Top 3 del mes")))
                .andExpect(content().string(containsString("Ana Pérez (vos)")))
                .andExpect(content().string(containsString("Bloqueada")))
                .andExpect(content().string(containsString("aria-checked=\"true\"")));
        mockMvc.perform(post("/donante/incentivos/insignias").session(sesion)
                        .param("insignia", "Corazón constante").param("visible", "false"))
                .andExpect(redirectedUrl("/donante/incentivos"))
                .andExpect(flash().attribute("avisoTitulo", "«Corazón constante» quedó oculta."));
        mockMvc.perform(post("/donante/incentivos/visibilidad").session(sesion).param("visibles", "false"))
                .andExpect(redirectedUrl("/donante/incentivos"));
        pagina(get("/donante/incentivos").session(sesion))
                .andExpect(content().string(containsString("Desactivado")))
                .andExpect(content().string(containsString("Oculta")));
    }

    // ------------------------------------------------------------ entidad

    @Test
    void entidadNecesidadesAltaEdicionBajaYReactivacion() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        pagina(get("/entidad/necesidades").session(sesion))
                .andExpect(content().string(containsString("Necesidades inactivas")))
                .andExpect(content().string(containsString("Camperas de abrigo")))
                .andExpect(content().string(containsString("data-dt-dialog-open=\"baja-NEC-002\"")))
                .andExpect(content().string(containsString("Historial de períodos · Abastecimiento de la despensa")))
                .andExpect(content().string(containsString("action=\"/entidad/necesidades\"")));

        mockMvc.perform(post("/entidad/necesidades").session(sesion).param("tipo", "EXTRAORDINARIA").param("descripcion", "Mesas")
                        .param("subcategoria", "Mobiliario").param("cantidad", "10").param("fechaLimite", java.time.LocalDate.now().plusDays(30).toString()))
                .andExpect(redirectedUrl("/entidad/necesidades"))
                .andExpect(flash().attribute("avisoTitulo", "Necesidad «Mesas» registrada."));
        mockMvc.perform(post("/entidad/necesidades").session(sesion).param("tipo", "RECURRENTE").param("descripcion", "Leche")
                        .param("subcategoria", "Lácteos").param("cantidad", "5"))
                .andExpect(redirectedUrl("/entidad/necesidades#nueva-necesidad"))
                .andExpect(flash().attribute("avisoTono", "danger"));

        pagina(get("/entidad/necesidades/NEC-001/editar").session(sesion))
                .andExpect(content().string(containsString("value=\"Abastecimiento de la despensa\"")))
                .andExpect(content().string(containsString("Frecuencia")));
        mockMvc.perform(post("/entidad/necesidades/NEC-001/editar").session(sesion).param("descripcion", "Despensa del mes")
                        .param("cantidad", "60").param("unidad", "kg").param("periodo", "Mensual"))
                .andExpect(redirectedUrl("/entidad/necesidades"));

        mockMvc.perform(post("/entidad/necesidades/NEC-002/baja").session(sesion))
                .andExpect(flash().attribute("avisoTitulo", "«Kits para higiene personal» pasó a necesidades inactivas."));
        mockMvc.perform(post("/entidad/necesidades/NEC-000/reactivar").session(sesion))
                .andExpect(redirectedUrl("/entidad/necesidades"));

        pagina(get("/entidad/necesidades").session(sesion))
                .andExpect(content().string(containsString("Mesas")))
                .andExpect(content().string(containsString("Despensa del mes")))
                .andExpect(content().string(containsString("Reactivar Kits para higiene personal")));
    }

    @Test
    void entidadDetalleDeDonacionEntregadaYFallida() throws Exception {
        pagina(get("/entidad/donaciones/DT-2026-025"))
                .andExpect(content().string(containsString("Bienes y cantidades")))
                .andExpect(content().string(containsString("Comprobante de recepción")))
                .andExpect(content().string(containsString("/img/publico/sillas.svg")));
        pagina(get("/entidad/donaciones/DT-2026-019"))
                .andExpect(content().string(containsString("Circuito de la incidencia")))
                .andExpect(content().string(containsString("Revisión administrativa")));
        pagina(get("/entidad/donaciones"))
                .andExpect(content().string(containsString("Por confirmar")))
                .andExpect(content().string(containsString("href=\"/entidad/donaciones/DT-2026-025\"")));
    }

    @Test
    void entidadConfirmaRecepcionOInformaNoRecibida() throws Exception {
        pagina(get("/entidad/donaciones/DT-2026-033/recepcion").param("modo", "no-recibida"))
                .andExpect(content().string(containsString("Informar que no fue recibida")));
        mockMvc.perform(post("/entidad/donaciones/DT-2026-033/no-recibida").param("justificacion", ""))
                .andExpect(redirectedUrl("/entidad/donaciones/DT-2026-033/recepcion?modo=no-recibida"));
        mockMvc.perform(post("/entidad/donaciones/DT-2026-033/no-recibida").param("justificacion", "No llegó"))
                .andExpect(redirectedUrl("/entidad/donaciones"))
                .andExpect(flash().attribute("noRecibida", "DT-2026-033"));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/entidad/donaciones/DT-2026-033/recepcion"))
                .andExpect(flash().attribute("avisoTono", "danger"));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/entidad/donaciones/DT-2026-033/recepcion")
                        .file(new org.springframework.mock.web.MockMultipartFile("archivo", "foto.jpg", "image/jpeg", new byte[] {1})))
                .andExpect(redirectedUrl("/entidad/donaciones"))
                .andExpect(flash().attribute("avisoTono", "success"));
    }

    @Test
    void entidadNotificaciones() throws Exception {
        pagina(get("/entidad/notificaciones"))
                .andExpect(content().string(containsString("La donación DT-2026-033 está en camino")));
    }

    // ------------------------------------------------------------ chofer

    @Test
    void choferIniciaRutaMarcaEntregasYFinaliza() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        pagina(get("/chofer").session(sesion))
                .andExpect(content().string(containsString("Ruta RUT-118")))
                .andExpect(content().string(containsString("Programada")));
        pagina(get("/chofer/hoja-de-ruta").session(sesion))
                .andExpect(content().string(containsString("Iniciar ruta")))
                .andExpect(content().string(containsString("disabled=\"disabled\"")));
        mockMvc.perform(post("/chofer/hoja-de-ruta/paradas/1/entregada").session(sesion))
                .andExpect(flash().attribute("avisoTitulo", "Primero iniciá la ruta."));
        mockMvc.perform(post("/chofer/hoja-de-ruta/iniciar").session(sesion))
                .andExpect(flash().attribute("avisoTitulo", "Ruta RUT-118 iniciada."));
        mockMvc.perform(post("/chofer/hoja-de-ruta/finalizar").session(sesion))
                .andExpect(flash().attribute("avisoTono", "warning"));
        mockMvc.perform(post("/chofer/hoja-de-ruta/paradas/1/entregada").session(sesion));
        mockMvc.perform(post("/chofer/hoja-de-ruta/paradas/2/entregada").session(sesion));
        pagina(get("/chofer/hoja-de-ruta").session(sesion))
                .andExpect(content().string(containsString("Finalizar ruta")));
        mockMvc.perform(post("/chofer/hoja-de-ruta/finalizar").session(sesion))
                .andExpect(flash().attribute("avisoTitulo", "Ruta RUT-118 finalizada."));
        pagina(get("/chofer/hoja-de-ruta").session(sesion))
                .andExpect(content().string(containsString("Ruta finalizada.")));
    }

    @Test
    void choferIngresaASuPanel() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mockMvc.perform(post("/login").session(sesion).param("email", "julian.romero@donatrack.org").param("contrasena", "demo"))
                .andExpect(redirectedUrl("/chofer"));
        pagina(get("/chofer").session(sesion))
                .andExpect(content().string(containsString("Julián Romero")))
                .andExpect(content().string(containsString("Chofer")));
    }

    // ------------------------------------------------------------ admin

    @Test
    void adminRutasDelDia() throws Exception {
        pagina(get("/admin/rutas"))
                .andExpect(content().string(containsString("RUT-119")))
                .andExpect(content().string(containsString("Carla Méndez")))
                .andExpect(content().string(not(containsString("/chofer"))));
        pagina(get("/admin/camiones")).andExpect(content().string(containsString("href=\"/admin/rutas\"")));
    }

    @Test
    void adminCategoriasAltaBajaYDuplicados() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        pagina(get("/admin/categorias").session(sesion))
                .andExpect(content().string(containsString("Catálogo de categorías")))
                .andExpect(content().string(containsString("Quitar la subcategoría Arroz")));
        mockMvc.perform(post("/admin/categorias").session(sesion).param("categoria", "Útiles escolares").param("subcategoria", "Cuadernos"))
                .andExpect(flash().attribute("avisoTitulo", "Categoría «Útiles escolares» agregada."));
        mockMvc.perform(post("/admin/categorias").session(sesion).param("categoria", "alimentos"))
                .andExpect(flash().attribute("avisoTono", "danger"));
        mockMvc.perform(post("/admin/categorias/Alimentos/subcategorias").session(sesion).param("subcategoria", "Legumbres"))
                .andExpect(flash().attribute("avisoTono", "success"));
        mockMvc.perform(post("/admin/categorias/Higiene/eliminar").session(sesion))
                .andExpect(redirectedUrl("/admin/categorias"));
        pagina(get("/admin/donaciones/nueva").param("donante", "ana-perez").session(sesion))
                .andExpect(content().string(containsString("Útiles escolares › Cuadernos")))
                .andExpect(content().string(containsString("Alimentos › Legumbres")))
                .andExpect(content().string(not(containsString("Higiene › Pañales"))));
    }

}
