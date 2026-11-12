package com.donatrack.cliente.web;

import static org.hamcrest.Matchers.containsString;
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

@WebMvcTest(controllers = InicioController.class)
@Import({ThymeleafAutoConfiguration.class, SeguridadWebConfig.class})
@MockitoBean(types = {ClienteAutenticacion.class, ProveedorAutenticacionDonaTrack.class})
class ClienteWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void inicioResponde200() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Conectamos donaciones con quienes más las necesitan")))
                .andExpect(content().string(containsString("2,847")));
    }

}
