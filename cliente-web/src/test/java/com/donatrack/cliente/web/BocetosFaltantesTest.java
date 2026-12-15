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

/** Pantallas de los bocetos del admin, y que donante y entidad no tienen bandeja de notificaciones. */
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

    // ------------------------------------------------------------ sin notificaciones en la app

    @Test
    void donanteYEntidadSinBandejaDeNotificaciones() throws Exception {
        mockMvc.perform(get("/donante/notificaciones").with(como("DONANTE"))).andExpect(status().isNotFound());
        mockMvc.perform(get("/entidad/notificaciones").with(como("ENTIDAD_BENEFICIARIA"))).andExpect(status().isNotFound());
    }

    @Test
    void adminSinCampanaDeNotificaciones() throws Exception {
        pagina(get("/admin").with(como("ADMIN")))
                .andExpect(content().string(not(containsString("dt-bell"))))
                .andExpect(content().string(containsString("href=\"/admin/entregas-fallidas\"")));
    }

    // ------------------------------------------------------------ admin

    @Test
    void panelAdmin_losAccesosRapidosVanArribaDePendientesYFallidas() throws Exception {
        String html = pagina(get("/admin").with(como("ADMIN"))).andReturn().getResponse().getContentAsString();
        int atajos = html.indexOf("Accesos rápidos");
        org.junit.jupiter.api.Assertions.assertTrue(atajos > 0 && atajos < html.indexOf("panel-pendientes")
                && atajos < html.indexOf("panel-fallidas"), "Accesos rápidos tiene que estar antes de Pendientes y Entregas fallidas");
        String atajosHtml = html.substring(atajos, html.indexOf("</section>", atajos));
        for (String texto : new String[] {"Agregar donante", "Usuarios internos", "Agregar camión"}) {
            org.junit.jupiter.api.Assertions.assertTrue(atajosHtml.contains(texto), "Falta el atajo " + texto);
        }
        org.junit.jupiter.api.Assertions.assertFalse(atajosHtml.contains("Ranking mensual") || atajosHtml.contains("Importar donantes"));
    }

    @Test
    void miCuenta_losTresBotonesVanEnElPopUpAncho() throws Exception {
        String html = pagina(get("/admin").with(como("ADMIN"))).andReturn().getResponse().getContentAsString();
        int modal = html.indexOf("dt-modal dt-modal--cuenta");
        org.junit.jupiter.api.Assertions.assertTrue(modal > 0, "El pop-up de Mi cuenta tiene que usar la versión ancha");
        String pie = html.substring(html.indexOf("dt-modal__foot", modal), html.indexOf("</dialog>", modal));
        for (String boton : new String[] {"Ir a mi panel", "Cambiar contraseña", "Cerrar sesión"}) {
            org.junit.jupiter.api.Assertions.assertTrue(pie.contains(boton), "Falta " + boton);
        }
    }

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
