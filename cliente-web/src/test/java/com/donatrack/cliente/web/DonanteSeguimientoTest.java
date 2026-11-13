package com.donatrack.cliente.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import com.donatrack.cliente.web.donante.DonanteController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = DonanteController.class)
@Import(ThymeleafAutoConfiguration.class)
class DonanteSeguimientoTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void muestraSeguimientoMockYMapaEsquematico() throws Exception {
        mockMvc.perform(get("/donante/seguimiento/DT-2026-033"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Seguimiento de donación")))
                .andExpect(content().string(containsString("AB 123 CD")))
                .andExpect(content().string(containsString("Av. Cabildo y Juramento, Belgrano, CABA")))
                .andExpect(content().string(containsString("12/11/2026 · 14:32")))
                .andExpect(content().string(containsString("RECORRIDO SIMULADO")))
                .andExpect(content().string(containsString("no representan una posición en tiempo real")))
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString("th:replace"))));
    }

    @Test
    void noMuestraSeguimientoParaDonacionesSinEntregaActiva() throws Exception {
        mockMvc.perform(get("/donante/seguimiento/DT-2026-041"))
                .andExpect(status().isNotFound());
    }
}
