package com.donatrack.cliente.conexiones;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.donatrack.cliente.conexiones.errores.MensajesError;
import com.donatrack.cliente.conexiones.errores.AvisosConexion;

@WebMvcTest(controllers = ControladorDePrueba.class)
@Import(ThymeleafAutoConfiguration.class)
// Prueba el manejo de errores de conexión, no el login: sin los filtros de seguridad (ni CSRF).
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
class AvisosConexionVistaTest {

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

    @Test
    void muestraElAvisoEnLaMismaVista() throws Exception {
        servidor.responder("GET", "/api/entidades/5", 500, null, "");

        mockMvc.perform(get("/prueba/render"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(MensajesError.paraEstado(500, null))))
                .andExpect(content().string(containsString("class=\"dt-toasts\"")))
                .andExpect(content().string(containsString("role=\"alert\"")));
    }

    @Test
    void elAvisoSobreviveAUnRedirect() throws Exception {
        servidor.responder("GET", "/api/entidades/5", 500, null, "");
        String mensaje = MensajesError.paraEstado(500, null);

        mockMvc.perform(post("/prueba/redirect"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/prueba/limpia"))
                .andExpect(flash().attribute(AvisosConexion.ATRIBUTO_FLASH, List.of(mensaje)));

        mockMvc.perform(get("/prueba/limpia").flashAttr(AvisosConexion.ATRIBUTO_FLASH, List.of(mensaje)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(mensaje)));
    }

    @Test
    void unAvisoNuevoNoPisaAlQueVieneDelFlash() throws Exception {
        servidor.responder("GET", "/api/entidades/5", 500, null, "");

        mockMvc.perform(get("/prueba/render").flashAttr(AvisosConexion.ATRIBUTO_FLASH, List.of("Aviso previo")))
                .andExpect(content().string(containsString("Aviso previo")))
                .andExpect(content().string(containsString(MensajesError.paraEstado(500, null))));
    }

    @Test
    void sinAvisosNoDibujaElContenedor() throws Exception {
        mockMvc.perform(get("/prueba/limpia"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("dt-toasts"))));
    }

    @Test
    void detalleConHtmlSeMuestraEscapado() throws Exception {
        servidor.responder("GET", "/api/entidades/5", 400, "application/problem+json", "{\"detail\":\"<b>x</b>\"}");

        mockMvc.perform(get("/prueba/render"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;b&gt;x&lt;/b&gt;")))
                .andExpect(content().string(not(containsString("<b>x</b>"))));
    }

    @Test
    void variosAvisosSeMuestranTodos() throws Exception {
        servidor.responder("GET", "/api/entidades/5", 500, null, "");
        servidor.responder("GET", "/api/entidades/6", 404, null, "");

        mockMvc.perform(get("/prueba/doble"))
                .andExpect(content().string(containsString(MensajesError.paraEstado(500, null))))
                .andExpect(content().string(containsString(MensajesError.paraEstado(404, null))));
    }

}
