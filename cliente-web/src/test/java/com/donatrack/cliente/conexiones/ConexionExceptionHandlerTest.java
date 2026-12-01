package com.donatrack.cliente.conexiones;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import com.donatrack.cliente.conexiones.errores.MensajesError;
import com.donatrack.cliente.conexiones.errores.AvisosConexion;

@WebMvcTest(controllers = ControladorDePrueba.class)
@Import(ThymeleafAutoConfiguration.class)
// Prueba el manejo de errores de conexión, no el login: sin los filtros de seguridad (ni CSRF).
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
class ConexionExceptionHandlerTest {

    private static final String MENSAJE = "Falló el servicio de prueba";

    @Autowired
    private MockMvc mockMvc;

    private ServidorDePrueba servidor;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = ServidorDePrueba.iniciar();
        ControladorDePrueba.conexion = new ConexionDePrueba(servidor.url(), Duration.ofSeconds(5));
    }

    @AfterEach
    void cerrar() {
        servidor.close();
    }

    private void esPaginaDeError(ResultActions resultado, String mensaje) throws Exception {
        resultado.andExpect(status().isBadGateway())
                .andExpect(view().name("error-conexion"))
                .andExpect(header().doesNotExist("Location"))
                .andExpect(content().string(containsString(mensaje)));
    }

    @Test
    void conRefererDelMismoHostRedirigeYConservaElAviso() throws Exception {
        mockMvc.perform(get("/prueba/sin-capturar").header("Referer", "http://localhost/prueba/otra?x=1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/prueba/otra?x=1"))
                .andExpect(flash().attribute(AvisosConexion.ATRIBUTO_FLASH, List.of(MENSAJE)));
    }

    @Test
    void unPostQueFallaVuelveAlFormularioAunqueSeaLaMismaUrl() throws Exception {
        mockMvc.perform(post("/prueba/sin-capturar").header("Referer", "http://localhost/prueba/sin-capturar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/prueba/sin-capturar"))
                .andExpect(flash().attribute(AvisosConexion.ATRIBUTO_FLASH, List.of(MENSAJE)));
    }

    @Test
    void sinRefererMuestraLaPaginaDeError() throws Exception {
        esPaginaDeError(mockMvc.perform(get("/prueba/sin-capturar")), MENSAJE);
    }

    @Test
    void refererIgualALaUrlActualNoRedirige() throws Exception {
        esPaginaDeError(mockMvc.perform(
                get("/prueba/sin-capturar").header("Referer", "http://localhost/prueba/sin-capturar")), MENSAJE);
    }

    @Test
    void refererDeOtroHostSeIgnora() throws Exception {
        esPaginaDeError(mockMvc.perform(
                get("/prueba/sin-capturar").header("Referer", "http://evil.example/x")), MENSAJE);
    }

    @Test
    void refererConDobleBarraSeIgnora() throws Exception {
        esPaginaDeError(mockMvc.perform(
                get("/prueba/sin-capturar").header("Referer", "http://localhost//evil.example/x")), MENSAJE);
    }

    @Test
    void sinAvisoIgualSeMuestra() throws Exception {
        servidor.responder("GET", "/api/entidades/5", 500, null, "");

        esPaginaDeError(mockMvc.perform(get("/prueba/sin-capturar-sin-aviso")), MensajesError.paraEstado(500, null));
    }

}
