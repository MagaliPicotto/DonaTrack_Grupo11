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
class BotonFragmentTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rendersVariantsAndSizes() throws Exception {
        mockMvc.perform(get("/componentes/botones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dt-btn dt-btn--primary dt-btn--md")))
                .andExpect(content().string(containsString("dt-btn dt-btn--danger dt-btn--md")))
                .andExpect(content().string(containsString("dt-btn dt-btn--primary dt-btn--sm")))
                .andExpect(content().string(containsString("dt-btn dt-btn--primary dt-btn--lg dt-btn--full")))
                .andExpect(content().string(containsString("type=\"submit\"")));
    }

    @Test
    void rendersLinkAndDisabledVariants() throws Exception {
        mockMvc.perform(get("/componentes/botones"))
                .andExpect(content().string(containsString("<a href=\"/\"")))
                .andExpect(content().string(containsString("disabled=\"disabled\"")))
                .andExpect(content().string(not(containsString("th:replace"))))
                .andExpect(content().string(not(containsString("th:text"))));
    }

}
