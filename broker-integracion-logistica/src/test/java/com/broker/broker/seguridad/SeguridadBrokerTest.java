package com.broker.broker.seguridad;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.broker.broker.camion.controllers.CamionController;
import com.broker.broker.camion.service.EnrutadorCamion;
import com.broker.broker.ruta.controllers.RutaController;
import com.broker.broker.ruta.service.EnrutadorRuta;

@WebMvcTest(controllers = {RutaController.class, CamionController.class})
@Import({SeguridadConfig.class, InterceptorTokenInterno.class})
@EnableConfigurationProperties(SeguridadProperties.class)
@TestPropertySource(properties = {"app.autenticacion.token-interno=interno", "app.autenticacion.url=http://auth",
    "spring.mvc.servlet.path=/api"})
class SeguridadBrokerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClienteAutenticacion clienteAutenticacion;

    @MockitoBean(name = "autorizacion")
    private Autorizacion autorizacion;

    @MockitoBean
    private EnrutadorRuta enrutadorRuta;

    @MockitoBean
    private EnrutadorCamion enrutadorCamion;

    @Test
    void sinToken_401() throws Exception {
        mvc.perform(get("/api/rutas").servletPath("/api").param("patente", "AA123BB").param("fecha", "2026-11-12"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void choferPuedeIniciarRuta() throws Exception {
        usuario("jwt-chofer", "CHOFER");
        when(enrutadorRuta.iniciarRuta(any(), any())).thenReturn(ResponseEntity.ok("ok"));

        mvc.perform(post("/api/rutas/iniciar").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-11-12"))
            .andExpect(status().isOk());
    }

    @Test
    void donanteNoPuedeOperarRutas_403() throws Exception {
        usuario("jwt-donante", "DONANTE");

        mvc.perform(post("/api/rutas/iniciar").servletPath("/api").header("Authorization", "Bearer jwt-donante")
                .param("patente", "AA123BB").param("fecha", "2026-11-12"))
            .andExpect(status().isForbidden());
    }

    @Test
    void altaDeCamion_soloAdmin() throws Exception {
        usuario("jwt-admin", "ADMIN");
        usuario("jwt-chofer", "CHOFER");
        when(enrutadorCamion.agregar(any())).thenReturn(ResponseEntity.status(201).body("creado"));
        String camion = "{\"patente\":\"AA123BB\"}";

        mvc.perform(post("/api/camiones").servletPath("/api").header("Authorization", "Bearer jwt-admin")
                .contentType("application/json").content(camion))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/camiones").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .contentType("application/json").content(camion))
            .andExpect(status().isForbidden());
    }

    @Test
    void tokenInterno_noAlcanzaParaElAbmDeCamiones() throws Exception {
        mvc.perform(get("/api/camiones").servletPath("/api").header("Authorization", "Bearer interno"))
            .andExpect(status().isForbidden());
    }

    private void usuario(String token, String rol) {
        when(clienteAutenticacion.validar(token)).thenReturn(new ResultadoValidacion(true, "u-" + rol, "x@mail.com", rol));
    }
}
