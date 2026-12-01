package com.donatrack.cliente.web;

import static com.donatrack.cliente.SeguridadDePrueba.como;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.server.ResponseStatusException;

import com.donatrack.cliente.SeguridadDePrueba;
import com.donatrack.cliente.web.donante.DonanteApi;
import com.donatrack.cliente.web.donante.DonanteApi.Donacion;
import com.donatrack.cliente.web.donante.DonanteApi.EventoHistorial;
import com.donatrack.cliente.web.donante.DonanteApi.Seguimiento;
import com.donatrack.cliente.web.donante.DonanteController;

/** Mis donaciones, detalle con historial y seguimiento del donante (R5, R9), con DonanteApi simulada. */
@WebMvcTest(controllers = DonanteController.class)
@Import({ThymeleafAutoConfiguration.class, SeguridadDePrueba.class})
class DonanteDonacionesTest {

    private static final Donacion ARROZ = new Donacion("id-1", "D-11111111", "Arroz 1 kg", "Alimentos", "Arroz",
            "10/11/2026", "transito", "En tránsito", "info", "Comedor Los Pinos", "20", "kg",
            List.of(new EventoHistorial("10/11/2026 09:15", "En depósito", null, "neutral"),
                    new EventoHistorial("12/11/2026 14:32", "En tránsito", "Camión AB123CD", "info")),
            LocalDate.of(2026, 11, 10));

    private static final Donacion CAMPERAS = new Donacion("id-2", "D-22222222", "Camperas", "Ropa", "Abrigo",
            "01/11/2026", "entregada", "Entregada", "success", "Hogar San José", "5", "unidades", List.of(),
            LocalDate.of(2026, 11, 1));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DonanteApi api;

    @BeforeEach
    void datos() {
        when(api.donaciones(null, null, null)).thenReturn(List.of(ARROZ, CAMPERAS));
        when(api.donacion("D-11111111")).thenReturn(ARROZ);
        when(api.donacion("D-22222222")).thenReturn(CAMPERAS);
        when(api.donacion("no-existe")).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Donación no encontrada"));
        when(api.seguimientos(any())).thenReturn(List.of(
                new Seguimiento("D-11111111", "Arroz 1 kg", "Comedor Los Pinos", "AB123CD", -34.6, -58.4, "12/11/2026 14:32")));
    }

    private ResultActions pagina(String url) throws Exception {
        return mockMvc.perform(get(url).with(como("DONANTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("${"))))
                .andExpect(content().string(not(containsString("th:replace"))));
    }

    @Test
    void misDonacionesListaTodasConResumenYFiltros() throws Exception {
        pagina("/donante/donaciones")
                .andExpect(content().string(containsString("Mis donaciones")))
                .andExpect(content().string(containsString("/donante/donaciones/D-11111111")))
                .andExpect(content().string(containsString("Comedor Los Pinos")))
                .andExpect(content().string(containsString("Hogar San José")))
                .andExpect(content().string(containsString("Filtrar donaciones")));
    }

    @Test
    void filtraPorEstadoYPorCategoria() throws Exception {
        pagina("/donante/donaciones?estado=entregada")
                .andExpect(content().string(containsString("Hogar San José")))
                .andExpect(content().string(not(containsString("Comedor Los Pinos"))));
        pagina("/donante/donaciones?categoria=Alimentos&subcategoria=Arroz")
                .andExpect(content().string(containsString("D-11111111")))
                .andExpect(content().string(not(containsString("/donante/donaciones/D-22222222"))));
    }

    @Test
    void sinCoincidenciasMuestraElEstadoVacio() throws Exception {
        pagina("/donante/donaciones?categoria=Mobiliario")
                .andExpect(content().string(containsString("No encontramos donaciones")));
    }

    @Test
    void detalleMuestraElHistorialConHora() throws Exception {
        pagina("/donante/donaciones/D-11111111")
                .andExpect(content().string(containsString("Detalle de donación")))
                .andExpect(content().string(containsString("Arroz 1 kg")))
                .andExpect(content().string(containsString("Historial de estados")))
                .andExpect(content().string(containsString("12/11/2026 14:32")))
                .andExpect(content().string(containsString("/donante/seguimiento/D-11111111")));
        mockMvc.perform(get("/donante/donaciones/no-existe").with(como("DONANTE"))).andExpect(status().isNotFound());
    }

    @Test
    void seguimientoSoloParaLasQueEstanEnCamino() throws Exception {
        pagina("/donante/seguimiento/D-11111111")
                .andExpect(content().string(containsString("Seguimiento de entregas")))
                .andExpect(content().string(containsString("Camión: AB123CD")))
                .andExpect(content().string(containsString("Destino: Comedor Los Pinos")));
        mockMvc.perform(get("/donante/seguimiento/D-22222222").with(como("DONANTE"))).andExpect(status().isNotFound());
    }

    @Test
    void sinEntregasEnCaminoMuestraElEstadoVacio() throws Exception {
        when(api.donaciones(null, null, null)).thenReturn(List.of(CAMPERAS));
        when(api.seguimientos(List.of())).thenReturn(List.of());
        pagina("/donante/seguimiento")
                .andExpect(content().string(containsString("No hay entregas en camino")));
    }

    @Test
    void otroRolNoEntra() throws Exception {
        mockMvc.perform(get("/donante/donaciones").with(como("ENTIDAD_BENEFICIARIA"))).andExpect(status().isForbidden());
    }
}
