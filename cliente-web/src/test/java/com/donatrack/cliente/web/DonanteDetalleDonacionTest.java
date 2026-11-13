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
class DonanteDetalleDonacionTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void muestraDetalleEHistorialDeLaDonacion() throws Exception {
        mockMvc.perform(get("/donante/donaciones/DT-2026-033"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Detalle de donación")))
                .andExpect(content().string(containsString("Artículos de higiene personal")))
                .andExpect(content().string(containsString("Hogar San José")))
                .andExpect(content().string(containsString("Historial de estados")))
                .andExpect(content().string(containsString("En tránsito")))
                .andExpect(content().string(containsString("/donante/seguimiento/DT-2026-033")))
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString("th:replace"))));
    }

    @Test
    void devuelve404ParaUnaDonacionQueNoEstaEnLosDatosMock() throws Exception {
        mockMvc.perform(get("/donante/donaciones/no-existe"))
                .andExpect(status().isNotFound());
    }
}
