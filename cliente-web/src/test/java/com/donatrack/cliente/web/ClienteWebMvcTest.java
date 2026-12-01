package com.donatrack.cliente.web;

import static org.hamcrest.Matchers.containsString;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.donatrack.cliente.publico.api.mock.DonacionesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.RankingPublicoApiMock;

@WebMvcTest(controllers = InicioController.class)
@Import({ThymeleafAutoConfiguration.class, DonacionesPublicasApiMock.class, RankingPublicoApiMock.class,
        com.donatrack.cliente.SeguridadDePrueba.class})
class ClienteWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void inicioResponde200() throws Exception {
        // Las estadísticas salen de DonacionesPublicasApi con separador de miles es-AR (2847 → "2.847").
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Conectamos donaciones con quienes más las necesitan")))
                .andExpect(content().string(containsString("2.847")));
    }

}
