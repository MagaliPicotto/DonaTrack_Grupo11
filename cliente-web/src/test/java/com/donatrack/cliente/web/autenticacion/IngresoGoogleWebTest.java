package com.donatrack.cliente.web.autenticacion;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.donatrack.cliente.conexiones.Conexion;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.seguridad.ClienteAutenticacion;
import com.donatrack.cliente.seguridad.ErrorServicioException;
import com.donatrack.cliente.seguridad.IngresoConGoogle;
import com.donatrack.cliente.seguridad.ProveedorAutenticacionDonaTrack;
import com.donatrack.cliente.seguridad.RenovadorTokens;
import com.donatrack.cliente.seguridad.SeguridadWebConfig;
import com.donatrack.cliente.seguridad.SesionAutenticacion;
import com.donatrack.cliente.seguridad.TokensSesion;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.web.CatalogoUbicaciones;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Iniciar sesión con Google y completar el registro la primera vez. */
@WebMvcTest(controllers = {IngresoGoogleController.class, AutenticacionController.class})
@Import({ThymeleafAutoConfiguration.class, SeguridadWebConfig.class, IngresoConGoogle.class, CatalogoUbicaciones.class})
class IngresoGoogleWebTest {

    private static final String VUELTA = "http://localhost/login/google/vuelta";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClienteAutenticacion autenticacion;

    @MockitoBean
    private ProveedorAutenticacionDonaTrack proveedor;

    @MockitoBean
    private RenovadorTokens renovadorTokens;

    @MockitoBean
    private ConexionDonaciones donaciones;

    private final Conexion donacionesSinAviso = org.mockito.Mockito.mock(Conexion.class);

    @BeforeEach
    void conexionSinAviso() {
        when(donaciones.sinAviso()).thenReturn(donacionesSinAviso);
    }

    // ------------------------------------------------------------ ir a Google

    @Test
    void continuarConGoogle_guardaElStateYMandaElNavegadorAKeycloak() throws Exception {
        when(autenticacion.urlInicioGoogle(eq(VUELTA), anyString())).thenReturn("http://keycloak/auth?x=1");

        MvcResult resultado = mvc.perform(get("/login/google")).andExpect(redirectedUrl("http://keycloak/auth?x=1")).andReturn();

        Object state = resultado.getRequest().getSession().getAttribute("dt.google.state");
        verify(autenticacion).urlInicioGoogle(VUELTA, (String) state);
    }

    @Test
    void googleSinConfigurar_vuelveAlLoginConUnAviso() throws Exception {
        when(autenticacion.urlInicioGoogle(anyString(), anyString())).thenThrow(new ErrorServicioException(404, "no"));

        mvc.perform(get("/login/google")).andExpect(redirectedUrl("/login?google=no-disponible"));
        mvc.perform(get("/login").param("google", "no-disponible"))
            .andExpect(content().string(containsString("Por ahora no se puede iniciar sesión con Google")));
    }

    @Test
    void elLoginMuestraElBotonDeGoogle() throws Exception {
        mvc.perform(get("/login")).andExpect(content().string(containsString("href=\"/login/google\"")))
            .andExpect(content().string(containsString("Continuar con Google")));
    }

    // ------------------------------------------------------------ vuelta

    @Test
    void vuelta_conOtroState_noIniciaSesion() throws Exception {
        mvc.perform(get("/login/google/vuelta").param("code", "c").param("state", "otro").session(sesionConState("bueno")))
            .andExpect(redirectedUrl("/login?google=error"));
        verify(autenticacion, never()).loginGoogle(anyString(), anyString());
    }

    @Test
    void vuelta_cancelada_avisaEnElLogin() throws Exception {
        mvc.perform(get("/login/google/vuelta").param("error", "access_denied").param("state", "bueno"))
            .andExpect(redirectedUrl("/login?google=cancelado"));
    }

    @Test
    void vuelta_primeraVez_vaACompletarElRegistro() throws Exception {
        SesionAutenticacion sesion = sesion(null);
        when(autenticacion.loginGoogle("c", VUELTA)).thenReturn(sesion);
        when(proveedor.autenticacionDe(sesion)).thenReturn(autenticado(usuario(UsuarioWeb.REGISTRO_PENDIENTE)));

        mvc.perform(get("/login/google/vuelta").param("code", "c").param("state", "bueno").session(sesionConState("bueno")))
            .andExpect(redirectedUrl("/registro/completar"));
    }

    @Test
    void vuelta_cuentaQueYaExistia_entraASuArea() throws Exception {
        SesionAutenticacion sesion = sesion("DONANTE");
        when(autenticacion.loginGoogle("c", VUELTA)).thenReturn(sesion);
        when(proveedor.autenticacionDe(sesion)).thenReturn(autenticado(usuario("DONANTE")));

        mvc.perform(get("/login/google/vuelta").param("code", "c").param("state", "bueno").session(sesionConState("bueno")))
            .andExpect(redirectedUrl("/donante"));
    }

    // ------------------------------------------------------------ registro pendiente

    @Test
    void registroPendiente_cualquierPaginaLoLlevaACompletar() throws Exception {
        for (String ruta : List.of("/", "/donante", "/login", "/registro/donante")) {
            mvc.perform(get(ruta).with(pendiente())).andExpect(redirectedUrl("/registro/completar"));
        }
    }

    @Test
    void completar_eligeDonanteOEntidadYElEmailEsElDeGoogle() throws Exception {
        mvc.perform(get("/registro/completar").with(pendiente()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Terminá de crear tu cuenta")))
            .andExpect(content().string(containsString("ana@gmail.com")))
            .andExpect(content().string(containsString("href=\"/registro/completar/donante\"")))
            .andExpect(content().string(containsString("href=\"/registro/completar/entidad\"")));
        for (String tipo : List.of("donante", "entidad")) {
            mvc.perform(get("/registro/completar/" + tipo).with(pendiente()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/registro/completar/" + tipo + "\"")))
                .andExpect(content().string(containsString("value=\"ana@gmail.com\"")))
                .andExpect(content().string(not(containsString("name=\"contrasena\""))))
                .andExpect(content().string(containsString("Terminar y entrar")));
        }
    }

    @Test
    void completar_soloLoUsaQuienTieneElRegistroPendiente() throws Exception {
        mvc.perform(get("/registro/completar").with(authentication(autenticado(usuario("DONANTE")))))
            .andExpect(status().isForbidden());
    }

    @Test
    void completarDonante_creaLaPersonaConElEmailDeGoogleYEntraConElRolNuevo() throws Exception {
        SesionAutenticacion renovada = sesion("DONANTE");
        when(autenticacion.refrescar("refresh")).thenReturn(renovada);
        when(proveedor.autenticacionDe(renovada)).thenReturn(autenticado(usuario("DONANTE")));

        mvc.perform(post("/registro/completar/donante").with(pendiente())
                .param("nombre", "Ana").param("apellido", "Pérez").param("genero", "FEMENINO").param("tipoDocumento", "DNI")
                .param("numeroDocumento", "40111222").param("correo", "otra@mail.com").param("calle", "Corrientes")
                .param("altura", "100").param("ciudad", "c-1").param("provincia", "p-1"))
            .andExpect(redirectedUrl("/donante"));

        // El correo es siempre el de la cuenta de Google, aunque manden otro.
        verify(donacionesSinAviso).postRequest(eq("/registro/completar/donante"), isNull(), argThat(datos ->
            "ana@gmail.com".equals(new ObjectMapper().valueToTree(datos).path("personaGenerica").path("contactos").get(0)
                .path("detalle").asText())), eq(Object.class));
    }

    @Test
    void completar_errorDeDonaciones_vuelveAlFormularioConElError() throws Exception {
        when(donacionesSinAviso.postRequest(anyString(), any(), any(), any(Class.class)))
            .thenThrow(new ConexionException("donaciones", 409, "Ya hay una entidad registrada con ese CUIT.", null));

        mvc.perform(post("/registro/completar/entidad").with(pendiente()).param("razonSocial", "Comedor").param("cuit", "30111111111")
                .param("tipoJuridico", "ONG").param("rubro", "Comedor").param("calle", "Corrientes 100").param("localidad", "CABA")
                .param("telefono", "1144445555"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Ya hay una entidad registrada con ese CUIT.")))
            .andExpect(content().string(containsString("value=\"Comedor\"")));
        verify(autenticacion, never()).refrescar(anyString());
    }

    // ------------------------------------------------------------ utilidades

    private static MockHttpSession sesionConState(String state) {
        MockHttpSession sesion = new MockHttpSession();
        sesion.setAttribute("dt.google.state", state);
        return sesion;
    }

    @Test
    void completarElRegistro_ofreceLasProvinciasYCiudadesDelCatalogo() throws Exception {
        when(donacionesSinAviso.getRequest(eq("/ubicaciones"), isNull(), eq(com.fasterxml.jackson.databind.JsonNode.class)))
            .thenReturn(new ObjectMapper().readTree("{\"Córdoba\":[\"Río Cuarto\"],\"Mendoza\":[\"Godoy Cruz\"]}"));

        for (String ruta : List.of("/registro/completar/donante", "/registro/completar/entidad")) {
            mvc.perform(get(ruta).with(pendiente()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<option value=\"Córdoba\">Córdoba</option>")))
                .andExpect(content().string(containsString("<option value=\"Mendoza\">Mendoza</option>")))
                .andExpect(content().string(containsString("Río Cuarto")));
        }
    }

    @Test
    void completarElRegistro_elBotonDeUsuarioAbreMiCuentaConCerrarSesion() throws Exception {
        for (String ruta : List.of("/registro/completar", "/registro/completar/donante", "/registro/completar/entidad")) {
            mvc.perform(get(ruta).with(pendiente()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-dt-dialog-open=")))
                .andExpect(content().string(containsString("Registro sin completar")))
                .andExpect(content().string(containsString("Cerrar sesión")));
        }
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor pendiente() {
        var autenticado = authentication(autenticado(usuario(UsuarioWeb.REGISTRO_PENDIENTE)));
        return pedido -> csrf().postProcessRequest(autenticado.postProcessRequest(pedido));
    }

    private static Authentication autenticado(UsuarioWeb usuario) {
        return UsernamePasswordAuthenticationToken.authenticated(usuario, null,
            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol())));
    }

    private static UsuarioWeb usuario(String rol) {
        TokensSesion tokens = new TokensSesion("access", "refresh", Instant.now().plusSeconds(300), Instant.now().plusSeconds(1800));
        return new UsuarioWeb("u-g", "ana@gmail.com", rol, null, null, false, tokens);
    }

    private static SesionAutenticacion sesion(String rol) {
        return new SesionAutenticacion("access", "refresh", 300, 1800, "u-g", "ana@gmail.com", rol, false);
    }

    @Test
    void elStateSeUsaUnaSolaVez() throws Exception {
        SesionAutenticacion sesion = sesion("DONANTE");
        when(autenticacion.loginGoogle("c", VUELTA)).thenReturn(sesion);
        when(proveedor.autenticacionDe(sesion)).thenReturn(autenticado(usuario("DONANTE")));
        MockHttpSession conState = sesionConState("bueno");

        mvc.perform(get("/login/google/vuelta").param("code", "c").param("state", "bueno").session(conState));
        assertEquals(null, conState.getAttribute("dt.google.state"));
    }
}
