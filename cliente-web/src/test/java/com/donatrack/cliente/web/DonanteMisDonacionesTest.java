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
class DonanteMisDonacionesTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void muestraDonacionesMockConFiltrosYComponentesCompartidos() throws Exception {
        mockMvc.perform(get("/donante/donaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mis donaciones")))
                .andExpect(content().string(containsString("DT-2026-041")))
                .andExpect(content().string(containsString("/donante/donaciones/DT-2026-041")))
                .andExpect(content().string(containsString("En tránsito")))
                .andExpect(content().string(containsString("Filtrar donaciones")))
                .andExpect(content().string(containsString("dt-footer__links")))
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString("th:replace"))));
    }

    @Test
    void filtraLaListaConDatosMock() throws Exception {
        mockMvc.perform(get("/donante/donaciones").param("estado", "entregada"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Comedor Manos Abiertas")))
                .andExpect(content().string(not(containsString("Comedor Los Pinos"))));
    }

    @Test
    void combinaFiltrosDeCategoriaYSubcategoria() throws Exception {
        mockMvc.perform(get("/donante/donaciones")
                        .param("categoria", "Alimentos")
                        .param("subcategoria", "Arroz y legumbres"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("DT-2026-041")))
                .andExpect(content().string(not(containsString("DT-2026-017"))));
    }

    @Test
    void muestraEstadoVacioCuandoLosFiltrosNoEncuentranCoincidencias() throws Exception {
        mockMvc.perform(get("/donante/donaciones").param("categoria", "Mobiliario"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No encontramos donaciones")))
                .andExpect(content().string(not(containsString("DT-2026-041"))));
    }
}
