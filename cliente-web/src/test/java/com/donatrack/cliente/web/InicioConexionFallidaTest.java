package com.donatrack.cliente.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.publico.api.DonacionesPublicasApi;
import com.donatrack.cliente.publico.api.RankingPublicoApi;

/** Si los servicios no responden, la landing igual se muestra: cada sección queda en su estado vacío. */
@WebMvcTest(controllers = InicioController.class)
@Import({ThymeleafAutoConfiguration.class, com.donatrack.cliente.SeguridadDePrueba.class})
class InicioConexionFallidaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DonacionesPublicasApi donaciones;

    @MockitoBean
    private RankingPublicoApi ranking;

    @Test
    void sinServiciosLaLandingSeMuestraConLasSeccionesVacias() throws Exception {
        ConexionException caido = new ConexionException("donaciones", 0, "No se pudo conectar", null);
        when(donaciones.estadisticas()).thenThrow(caido);
        when(donaciones.entregadasDesde(any())).thenThrow(caido);
        when(donaciones.entregadasDesde(any(), anyInt())).thenThrow(caido);
        when(donaciones.fotosEntregas(anyInt())).thenThrow(caido);
        when(ranking.top3DelMesAnterior()).thenThrow(caido);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Conectamos donaciones con quienes más las necesitan")))
                .andExpect(content().string(containsString("Todavía no hay fotos")));
    }
}
