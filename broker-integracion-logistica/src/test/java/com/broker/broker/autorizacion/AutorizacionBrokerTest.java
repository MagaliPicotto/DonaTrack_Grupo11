package com.broker.broker.autorizacion;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.broker.broker.autorizacion.client.ClienteAutenticacion;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.autorizacion.models.UsuarioLogueado;
import com.broker.broker.autorizacion.service.GestorUsuarioActual;
import com.broker.broker.config.AutenticacionProperties;
import com.broker.broker.camion.controllers.CamionController;
import com.broker.broker.camion.service.EnrutadorCamion;
import com.broker.broker.excepciones.SinPermisoException;
import com.broker.broker.ruta.controllers.RutaController;
import com.broker.broker.ruta.service.EnrutadorRuta;

/**
 * El interceptor pide a autenticación los roles que declara cada endpoint ({@code @Roles}); autenticación decide.
 * Acá se simula esa decisión con el mock del cliente.
 */
@WebMvcTest(controllers = {RutaController.class, CamionController.class,
        com.broker.broker.camion.controllers.ChoferController.class})
@Import({GestorUsuarioActual.class, com.broker.broker.autorizacion.service.VerificadorChofer.class})
@EnableConfigurationProperties(AutenticacionProperties.class)
@TestPropertySource(properties = {"spring.mvc.servlet.path=/api", "app.autenticacion.token-interno=interno"})
class AutorizacionBrokerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClienteAutenticacion clienteAutenticacion;

    @MockitoBean
    private EnrutadorRuta enrutadorRuta;

    @MockitoBean
    private EnrutadorCamion enrutadorCamion;

    /** Logística: de acá sale qué choferes tiene habilitados cada camión. */
    @MockitoBean
    private com.broker.broker.donacion.client.ClienteLogisticaPropia logisticaPropia;

    /** El camión AA123BB lo pueden manejar los choferes indicados (ids de usuario). */
    private void camionConChoferes(String... ids) {
        String lista = String.join(",", java.util.Arrays.stream(ids).map(id -> "\"" + id + "\"").toList());
        when(logisticaPropia.obtenerCamion("AA123BB"))
            .thenReturn(ResponseEntity.ok("{\"patente\":\"AA123BB\",\"idsChoferes\":[" + lista + "]}"));
    }

    @Test
    void sinToken_401() throws Exception {
        mvc.perform(get("/api/rutas").servletPath("/api").param("patente", "AA123BB").param("fecha", "2026-11-12"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void choferPuedeIniciarRuta() throws Exception {
        usuario("jwt-chofer", Rol.CHOFER);
        camionConChoferes("u-CHOFER");
        when(enrutadorRuta.iniciarRuta(any(), any(), any())).thenReturn(ResponseEntity.ok("ok"));

        mvc.perform(post("/api/rutas/iniciar").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-11-12"))
            .andExpect(status().isOk());
    }

    @Test
    void donanteNoPuedeOperarRutas_403() throws Exception {
        usuario("jwt-donante", Rol.DONANTE);

        mvc.perform(post("/api/rutas/iniciar").servletPath("/api").header("Authorization", "Bearer jwt-donante")
                .param("patente", "AA123BB").param("fecha", "2026-11-12"))
            .andExpect(status().isForbidden());
    }

    @Test
    void rutasDelDia_soloAdmin_yElChoferSigueViendoLaSuya() throws Exception {
        usuario("jwt-admin", Rol.ADMIN);
        usuario("jwt-chofer", Rol.CHOFER);
        usuario("jwt-entidad", Rol.ENTIDAD_BENEFICIARIA);
        when(enrutadorRuta.obtenerRutasDelDia("2026-12-01")).thenReturn(ResponseEntity.ok("[]"));
        when(enrutadorRuta.obtenerRuta("AA123BB", "2026-12-01")).thenReturn(ResponseEntity.ok("{}"));
        camionConChoferes("u-CHOFER");

        // Sin patente: todas las rutas del día, para administración (y el seguimiento de entidad y donante), no el chofer.
        mvc.perform(get("/api/rutas").servletPath("/api").header("Authorization", "Bearer jwt-admin")
                .param("fecha", "2026-12-01"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/rutas").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("fecha", "2026-12-01"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/rutas").servletPath("/api").header("Authorization", "Bearer jwt-entidad")
                .param("fecha", "2026-12-01"))
            .andExpect(status().isOk());
        // Con patente: la ruta de un camión, igual que antes.
        mvc.perform(get("/api/rutas").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-12-01"))
            .andExpect(status().isOk());
        org.mockito.Mockito.verify(enrutadorRuta, org.mockito.Mockito.times(2)).obtenerRutasDelDia("2026-12-01");
        org.mockito.Mockito.verify(enrutadorRuta).obtenerRuta("AA123BB", "2026-12-01");
    }

    @Test
    void elChoferQueIniciaLaRutaQuedaRegistrado() throws Exception {
        usuario("jwt-chofer", Rol.CHOFER);
        camionConChoferes("u-CHOFER");
        when(enrutadorRuta.iniciarRuta(any(), any(), any())).thenReturn(ResponseEntity.ok("ok"));

        mvc.perform(post("/api/rutas/iniciar").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-12-02"))
            .andExpect(status().isOk());
        org.mockito.Mockito.verify(enrutadorRuta).iniciarRuta("AA123BB", "2026-12-02", "u-CHOFER");
    }

    @Test
    void elChoferFinalizaSuRecorridoConSuId() throws Exception {
        usuario("jwt-chofer", Rol.CHOFER);
        camionConChoferes("u-CHOFER");
        when(enrutadorRuta.finalizarRuta(any(), any(), any())).thenReturn(ResponseEntity.ok("ok"));

        mvc.perform(post("/api/rutas/finalizar").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-12-02"))
            .andExpect(status().isOk());
        org.mockito.Mockito.verify(enrutadorRuta).finalizarRuta("AA123BB", "2026-12-02", "u-CHOFER");
    }

    @Test
    void unChoferNoHabilitadoNoFinalizaElRecorrido_403() throws Exception {
        usuario("jwt-chofer", Rol.CHOFER);
        camionConChoferes("otro-chofer");

        mvc.perform(post("/api/rutas/finalizar").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-12-02"))
            .andExpect(status().isForbidden());
        org.mockito.Mockito.verify(enrutadorRuta, org.mockito.Mockito.never()).finalizarRuta(any(), any(), any());
    }

    @Test
    void unChoferNoHabilitadoEnElCamionNoOperaSuRuta_403() throws Exception {
        usuario("jwt-chofer", Rol.CHOFER);
        camionConChoferes("otro-chofer");

        mvc.perform(post("/api/rutas/iniciar").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-12-02"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/rutas/detalle").servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-12-02"))
            .andExpect(status().isForbidden());
        org.mockito.Mockito.verify(enrutadorRuta, org.mockito.Mockito.never()).iniciarRuta(any(), any(), any());
    }

    @Test
    void elAdminIniciaSinRegistrarseComoChofer() throws Exception {
        usuario("jwt-admin", Rol.ADMIN);
        when(enrutadorRuta.iniciarRuta(any(), any(), any())).thenReturn(ResponseEntity.ok("ok"));

        mvc.perform(post("/api/rutas/iniciar").servletPath("/api").header("Authorization", "Bearer jwt-admin")
                .param("patente", "AA123BB").param("fecha", "2026-12-02"))
            .andExpect(status().isOk());
        org.mockito.Mockito.verify(enrutadorRuta).iniciarRuta("AA123BB", "2026-12-02", null);
    }

    @Test
    void camionesDeUnChofer_soloLosPropiosOElAdmin() throws Exception {
        usuario("jwt-chofer", Rol.CHOFER);
        usuario("jwt-admin", Rol.ADMIN);
        when(enrutadorCamion.camionesDeChofer(any())).thenReturn(ResponseEntity.ok("[]"));

        mvc.perform(get("/api/choferes/u-CHOFER/camiones").servletPath("/api").header("Authorization", "Bearer jwt-chofer"))
            .andExpect(status().isOk());
        mvc.perform(get("/api/choferes/otro-chofer/camiones").servletPath("/api").header("Authorization", "Bearer jwt-chofer"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/choferes/otro-chofer/camiones").servletPath("/api").header("Authorization", "Bearer jwt-admin"))
            .andExpect(status().isOk());
    }

    @Test
    void reasignarElChoferDeUnaRuta_soloAdmin() throws Exception {
        usuario("jwt-chofer", Rol.CHOFER);
        usuario("jwt-admin", Rol.ADMIN);
        when(enrutadorRuta.reasignarChofer(any(), any(), any())).thenReturn(ResponseEntity.ok("ok"));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/rutas/chofer")
                .servletPath("/api").header("Authorization", "Bearer jwt-chofer")
                .param("patente", "AA123BB").param("fecha", "2026-12-02").param("idChofer", "u-CHOFER"))
            .andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/rutas/chofer")
                .servletPath("/api").header("Authorization", "Bearer jwt-admin")
                .param("patente", "AA123BB").param("fecha", "2026-12-02").param("idChofer", "u-CHOFER"))
            .andExpect(status().isOk());
    }

    @Test
    void altaDeCamion_soloAdmin() throws Exception {
        usuario("jwt-admin", Rol.ADMIN);
        usuario("jwt-chofer", Rol.CHOFER);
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
        usuario("interno", Rol.SERVICIO);

        mvc.perform(get("/api/camiones").servletPath("/api").header("Authorization", "Bearer interno"))
            .andExpect(status().isForbidden());
    }

    /** Simula a autenticación: responde quién es si su rol está entre los pedidos; si no, 403. */
    private void usuario(String token, Rol rol) {
        when(clienteAutenticacion.autorizar(eq(token), anyList())).thenAnswer(invocacion -> {
            List<Rol> roles = invocacion.getArgument(1);
            if (!roles.isEmpty() && !roles.contains(rol)) {
                throw new SinPermisoException("No tenés permiso para realizar esta operación.");
            }
            return new UsuarioLogueado("u-" + rol, "x@mail.com", rol);
        });
    }
}
