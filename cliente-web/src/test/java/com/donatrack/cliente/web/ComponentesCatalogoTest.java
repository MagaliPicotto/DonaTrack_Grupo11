package com.donatrack.cliente.web;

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
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.donatrack.cliente.seguridad.ClienteAutenticacion;
import com.donatrack.cliente.seguridad.ProveedorAutenticacionDonaTrack;
import com.donatrack.cliente.seguridad.SeguridadWebConfig;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = ComponentesController.class)
@Import({ThymeleafAutoConfiguration.class, SeguridadWebConfig.class})
@MockitoBean(types = {ClienteAutenticacion.class, ProveedorAutenticacionDonaTrack.class})
class ComponentesCatalogoTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void catalogoRenderizaTodosLosComponentes() throws Exception {
        mockMvc.perform(get("/componentes"))
                .andExpect(status().isOk())
                // navegación
                .andExpect(content().string(containsString("dt-nav__link is-active")))
                .andExpect(content().string(containsString("data-dt-nav-toggle")))
                .andExpect(content().string(containsString("Migas de pan")))
                .andExpect(content().string(containsString("dt-footer__links")))
                .andExpect(content().string(containsString("dt-tab is-active")))
                .andExpect(content().string(containsString("dt-chip is-active")))
                .andExpect(content().string(containsString("dt-stepper__fill")))
                // identidad e indicadores
                .andExpect(content().string(containsString("dt-logo dt-logo--lg")))
                .andExpect(content().string(containsString("dt-bell__count")))
                .andExpect(content().string(containsString("dt-iconbtn dt-iconbtn--danger")))
                .andExpect(content().string(containsString("dt-badge dt-badge--status dt-badge--success")))
                // tarjetas y listas
                .andExpect(content().string(containsString("dt-stat dt-stat--centered")))
                .andExpect(content().string(containsString("dt-tile")))
                .andExpect(content().string(containsString("dt-cardhead__title")))
                .andExpect(content().string(containsString("dt-item dt-item--danger")))
                .andExpect(content().string(containsString("Asignar")))
                // avisos y progreso
                .andExpect(content().string(containsString("dt-callout dt-callout--warning")))
                .andExpect(content().string(containsString("dt-toast dt-toast--success")))
                .andExpect(content().string(containsString("dt-empty")))
                .andExpect(content().string(containsString("dt-progress__done")))
                // formularios
                .andExpect(content().string(containsString("dt-field__msg--error")))
                .andExpect(content().string(containsString("data-dt-toggle-password")))
                .andExpect(content().string(containsString("dt-select-card")))
                .andExpect(content().string(containsString("Alimentos")))
                .andExpect(content().string(containsString("type=\"file\"")))
                // tabla
                .andExpect(content().string(containsString("Ana Pérez")))
                .andExpect(content().string(containsString("100 unidades de leche")))
                // nada sin resolver
                .andExpect(content().string(not(containsString("th:replace"))))
                .andExpect(content().string(not(containsString("th:text"))))
                .andExpect(content().string(not(containsString("th:if"))))
                .andExpect(content().string(not(containsString("${"))));
    }

}
