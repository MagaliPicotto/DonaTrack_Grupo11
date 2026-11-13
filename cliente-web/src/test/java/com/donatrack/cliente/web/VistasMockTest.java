package com.donatrack.cliente.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import com.donatrack.cliente.web.donante.DonanteIncentivosController;
import com.donatrack.cliente.web.donante.DonantePerfilController;
import com.donatrack.cliente.web.entidad.EntidadController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        DonanteIncentivosController.class,
        DonantePerfilController.class,
        EntidadController.class
})
@Import(ThymeleafAutoConfiguration.class)
class VistasMockTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void muestraIncentivosDeDonante() throws Exception {
        mockMvc.perform(get("/donante/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Colaborador")))
                .andExpect(content().string(containsString("Hábil donador")))
                .andExpect(content().string(not(containsString("puntos"))));
    }

    @Test
    void muestraPerfilDeDonante() throws Exception {
        mockMvc.perform(get("/donante/perfil"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Donaciones realizadas")))
                .andExpect(content().string(containsString("Hogar San José")));
    }

    @Test
    void muestraNecesidadesMockDeEntidad() throws Exception {
        mockMvc.perform(get("/entidad/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Abastecimiento de la despensa")))
                .andExpect(content().string(containsString("32 de 50 kg")))
                .andExpect(content().string(containsString("Crear una necesidad")));
    }

    @Test
    void muestraDonacionesAsignadasYAccionesSegunEstado() throws Exception {
        mockMvc.perform(get("/entidad/donaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Artículos de higiene personal")))
                .andExpect(content().string(containsString("Ver seguimiento")))
                .andExpect(content().string(containsString("Confirmar recepción")))
                .andExpect(content().string(not(containsString("DT-2026-040/recepcion"))));
    }

    @Test
    void permiteConfirmarSoloUnaRecepcionEnTransito() throws Exception {
        mockMvc.perform(get("/entidad/donaciones/DT-2026-033/recepcion"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Adjuntá una foto de recepción")))
                .andExpect(content().string(containsString("type=\"file\"")))
                .andExpect(content().string(containsString("required")));

        mockMvc.perform(get("/entidad/donaciones/DT-2026-040/recepcion"))
                .andExpect(status().isNotFound());
    }

    @Test
    void muestraSeguimientoYRechazaDonacionesSinEntregaActiva() throws Exception {
        mockMvc.perform(get("/entidad/seguimiento/DT-2026-033"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("RECORRIDO SIMULADO")))
                .andExpect(content().string(containsString("Camión en ruta")))
                .andExpect(content().string(containsString("no representan una posición en tiempo real")));

        mockMvc.perform(get("/entidad/seguimiento/DT-2026-040"))
                .andExpect(status().isNotFound());
    }
}
