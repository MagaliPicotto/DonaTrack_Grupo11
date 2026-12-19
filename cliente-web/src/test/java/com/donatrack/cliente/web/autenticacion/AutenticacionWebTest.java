package com.donatrack.cliente.web.autenticacion;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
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

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.donatrack.cliente.conexiones.Conexion;
import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.seguridad.ClienteAutenticacion;
import com.donatrack.cliente.seguridad.ErrorServicioException;
import com.donatrack.cliente.seguridad.ProveedorAutenticacionDonaTrack;
import com.donatrack.cliente.seguridad.RenovadorTokens;
import com.donatrack.cliente.seguridad.SeguridadWebConfig;
import com.donatrack.cliente.seguridad.TokensSesion;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.web.InicioController;

@WebMvcTest(controllers = {AutenticacionController.class, InicioController.class})
@Import({ThymeleafAutoConfiguration.class, SeguridadWebConfig.class})
class AutenticacionWebTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClienteAutenticacion clienteAutenticacion;

    @MockitoBean
    private ProveedorAutenticacionDonaTrack proveedor;

    @MockitoBean
    private RenovadorTokens renovadorTokens;

    @MockitoBean
    private ConexionDonaciones donaciones;

    // Los pide InicioController (la landing a la que redirigen login y logout).
    @MockitoBean
    private com.donatrack.cliente.publico.api.DonacionesPublicasApi donacionesPublicas;

    @MockitoBean
    private com.donatrack.cliente.publico.api.RankingPublicoApi rankingPublico;

    private final Conexion donacionesSinAviso = org.mockito.Mockito.mock(Conexion.class);

    @org.junit.jupiter.api.BeforeEach
    void conexionSinAviso() {
        when(donaciones.sinAviso()).thenReturn(donacionesSinAviso);
    }

    @Test
    void paginaDeLogin_esPublicaYTraeElTokenCsrf() throws Exception {
        mvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Iniciar sesión")))
            .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void paginaDeLogin_tarjetaConElFormularioYPanelDeDonaTrack() throws Exception {
        mvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("dt-login__tarjeta")))
            .andExpect(content().string(containsString("Cada donación, de punta a punta")))
            .andExpect(content().string(containsString("/img/publico/caja.svg")))
            .andExpect(content().string(containsString("href=\"/recuperar-contrasena\"")))
            .andExpect(content().string(containsString("href=\"/registro\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("${"))));
    }

    @Test
    void paginasDeAccesoPublicas_renderizan() throws Exception {
        for (String ruta : List.of("/registro", "/registro/donante", "/registro/entidad", "/recuperar-contrasena")) {
            mvc.perform(get(ruta)).andExpect(status().isOk());
        }
    }

    @Test
    void recuperarYRestablecer_tienenElMismoArmadoQueIniciarSesion() throws Exception {
        for (String ruta : List.of("/recuperar-contrasena", "/restablecer-contrasena?token=abc")) {
            mvc.perform(get(ruta))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dt-login__tarjeta")))
                .andExpect(content().string(containsString("Cada donación, de punta a punta")))
                .andExpect(content().string(containsString("/img/publico/caja.svg")));
        }
    }

    @Test
    void cambioObligatorio_renderizaElAvisoDeContrasenaTemporal() throws Exception {
        mvc.perform(get("/cuenta/cambiar-contrasena").with(authentication(autenticado(usuario("DONANTE", true)))))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Ingresaste con una contraseña temporal")));
    }

    @Test
    void loginConContrasenaTemporal_llevaACambiarLaContrasena() throws Exception {
        UsuarioWeb usuario = usuario("DONANTE", true);
        when(proveedor.supports(any())).thenReturn(true);
        when(proveedor.authenticate(any())).thenReturn(autenticado(usuario));

        mvc.perform(post("/login").with(csrf()).param("email", "ana@mail.com").param("contrasena", "Temporal123"))
            .andExpect(redirectedUrl("/cuenta/cambiar-contrasena"));
    }

    @Test
    void conContrasenaTemporal_cualquierPaginaRedirigeAlCambio() throws Exception {
        mvc.perform(get("/").with(authentication(autenticado(usuario("DONANTE", true)))))
            .andExpect(redirectedUrl("/cuenta/cambiar-contrasena"));
    }

    @Test
    void paginaPrivada_sinLogin_vaAlLogin() throws Exception {
        mvc.perform(get("/donante/donaciones"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("http://localhost/login"));
    }

    @Test
    void seccionDeOtroRol_403() throws Exception {
        mvc.perform(get("/admin/donantes").with(authentication(autenticado(usuario("DONANTE", false)))))
            .andExpect(status().isForbidden());
    }

    /** El cuerpo que se le mandó a donaciones, como JSON (los datos van como los arma el admin). */
    private com.fasterxml.jackson.databind.JsonNode enviado(String ruta) {
        org.mockito.ArgumentCaptor<Object> cuerpo = org.mockito.ArgumentCaptor.forClass(Object.class);
        verify(donacionesSinAviso).postRequest(eq(ruta), org.mockito.ArgumentMatchers.isNull(), cuerpo.capture(), eq(Object.class));
        return new com.fasterxml.jackson.databind.ObjectMapper().valueToTree(cuerpo.getValue());
    }

    @Test
    void registroDonante_armaLosDatosComoElAdminYLlamaADonaciones() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf())
                .param("nombre", "Ana").param("apellido", "Pérez").param("genero", "FEMENINO")
                .param("tipoDocumento", "DNI").param("numeroDocumento", "40111222").param("correo", "ana@mail.com")
                .param("contactoPredeterminado", "WHATSAPP").param("telefono", "1144445555").param("whatsapp", "1155556666")
                .param("calle", "Av. Callao").param("altura", "500").param("ciudad", "CABA").param("provincia", "Buenos Aires")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(redirectedUrl("/login"));

        com.fasterxml.jackson.databind.JsonNode cuerpo = enviado("/registro/donantes");
        assertEquals("UnaClave123", cuerpo.path("contrasena").asText());
        com.fasterxml.jackson.databind.JsonNode datos = cuerpo.path("datos");
        assertEquals("HUMANA", datos.path("tipoPersona").asText());
        assertEquals("40111222", datos.path("personaGenerica").path("documento").path("detalle").asText());
        assertEquals(500, datos.path("personaGenerica").path("direccion").path("numero").asInt());
        // Mail, SMS y WhatsApp, cada uno con su tipo; el predeterminado es el elegido.
        assertEquals("[MAIL, SMS, WHATSAPP]", java.util.stream.StreamSupport.stream(
            datos.path("personaGenerica").path("contactos").spliterator(), false).map(n -> n.path("tipo").asText()).toList().toString());
        assertTrue(datos.path("personaGenerica").path("contactos").get(2).path("esPredeterminado").asBoolean());
    }

    @Test
    void registroDonante_tieneLasMismasCardsQueElAdminYLaContrasena() throws Exception {
        mvc.perform(get("/registro/donante"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("href=\"/registro/donante?tipo=juridica\"")))
            .andExpect(content().string(containsString("Datos personales")))
            .andExpect(content().string(containsString("Medios de contacto")))
            .andExpect(content().string(containsString("name=\"contactoPredeterminado\"")))
            .andExpect(content().string(containsString("name=\"whatsapp\"")))
            .andExpect(content().string(containsString("name=\"contrasena\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Representantes designados"))));

        mvc.perform(get("/registro/donante").param("tipo", "juridica"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Datos de la organización")))
            .andExpect(content().string(containsString("name=\"razonSocial\"")))
            .andExpect(content().string(containsString("Representantes designados")))
            .andExpect(content().string(containsString("name=\"representantes[0].apellido\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("representantes[0].correo"))))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Datos personales"))));
    }

    @Test
    void registroDonanteJuridica_mandaLosRepresentantesSinCorreo() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf())
                .param("tipo", "juridica").param("razonSocial", "Alimentos del Sur SA").param("tipoJuridico", "EMPRESA")
                .param("rubro", "Alimentos").param("cuit", "30-71234567-8").param("correo", "contacto@sur.com")
                .param("calle", "Av. Callao").param("altura", "500").param("ciudad", "CABA").param("provincia", "Buenos Aires")
                .param("representantes[0].nombre", "Laura").param("representantes[0].apellido", "Gómez")
                .param("representantes[0].tipoDocumento", "DNI").param("representantes[0].documento", "30111222")
                .param("representantes[0].fechaNacimiento", "1985-04-02")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(redirectedUrl("/login"));

        com.fasterxml.jackson.databind.JsonNode datos = enviado("/registro/donantes").path("datos");
        assertEquals("JURIDICA", datos.path("tipoPersona").asText());
        assertEquals("Alimentos del Sur SA", datos.path("personaJuridica").path("razonSocial").asText());
        assertEquals("CUIT", datos.path("personaGenerica").path("documento").path("tipo").asText());
        com.fasterxml.jackson.databind.JsonNode rep = datos.path("personaJuridica").path("representantes").get(0);
        assertEquals("Laura", rep.path("nombre").asText());
        assertEquals("Gómez", rep.path("apellido").asText());
        assertEquals("30111222", rep.path("documento").path("detalle").asText());
        assertEquals("1985-04-02", rep.path("fechaNacimiento").asText());
        assertTrue(!rep.has("correo") && !rep.has("cargo"));
    }

    @Test
    void registroDonanteJuridica_agregarRepresentante_sumaUnoSinValidar() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf()).param("tipo", "juridica").param("accion", "agregar-representante")
                .param("representantes[0].nombre", "Laura"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("name=\"representantes[1].nombre\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Revisá los campos marcados."))));

        verify(donacionesSinAviso, never()).postRequest(anyString(), any(), any(), any(Class.class));
    }

    @Test
    void registroDonanteJuridica_quitarRepresentante_cadaUnoEnSuCard() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf()).param("tipo", "juridica").param("accion", "quitar-representante-0")
                .param("representantes[0].nombre", "Laura").param("representantes[1].nombre", "Pablo"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("value=\"Pablo\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("value=\"Laura\""))))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("quitar-representante-0"))));

        mvc.perform(post("/registro/donante").with(csrf()).param("tipo", "juridica").param("accion", "agregar-representante"))
            .andExpect(content().string(containsString("value=\"quitar-representante-1\"")))
            .andExpect(content().string(containsString("Representante 2")))
            // Cada card con su relleno (dt-card__body), como las demás.
            .andExpect(content().string(containsString("<div class=\"dt-card__body stack\">")));

        verify(donacionesSinAviso, never()).postRequest(anyString(), any(), any(), any(Class.class));
    }

    @Test
    void registroDonanteJuridica_conCamposFaltantes_marcaLosErroresSinLlamarAlServicio() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf())
                .param("tipo", "juridica").param("razonSocial", "Alimentos del Sur SA").param("cuit", "30712345678")
                .param("representantes[0].nombre", "Laura")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Revisá los campos marcados.")))
            .andExpect(content().string(containsString("Elegí el tipo de organización.")))
            .andExpect(content().string(containsString("Completá nombre, apellido y documento del representante.")))
            .andExpect(content().string(containsString("Datos de la organización")));

        verify(donacionesSinAviso, never()).postRequest(anyString(), any(), any(), any(Class.class));
    }

    @Test
    void registroEntidad_armaLosDatosComoElAdmin() throws Exception {
        mvc.perform(post("/registro/entidad").with(csrf()).param("razonSocial", "Comedor Norte").param("cuit", "30-71234567-8")
                .param("tipoJuridico", "ONG").param("rubro", "Comedor infantil").param("calle", "Av. Callao 500")
                .param("localidad", "CABA").param("provincia", "Buenos Aires").param("telefono", "1144445555")
                .param("correo", "comedor@norte.org").param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(redirectedUrl("/login"));

        com.fasterxml.jackson.databind.JsonNode datos = enviado("/registro/entidades").path("datos");
        assertEquals("Comedor Norte", datos.path("razonSocial").asText());
        assertEquals("Av. Callao", datos.path("direccion").path("calle").asText());
        assertEquals(500, datos.path("direccion").path("numero").asInt());
        assertEquals("SMS", datos.path("contactos").get(1).path("tipo").asText());
    }

    @Test
    void registro_contrasenasDistintas_muestraElErrorSinLlamarAlServicio() throws Exception {
        mvc.perform(post("/registro/entidad").with(csrf()).param("razonSocial", "Comedor")
                .param("contrasena", "UnaClave123").param("confirmacion", "OtraClave123"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Las contraseñas no coinciden.")))
            .andExpect(content().string(containsString("Ingresá un teléfono de contacto.")));

        verify(donacionesSinAviso, never()).postRequest(anyString(), any(), any(), any(Class.class));
    }

    @Test
    void registro_errorDelServicio_seMuestraAlUsuario() throws Exception {
        when(donacionesSinAviso.postRequest(anyString(), any(), any(), any(Class.class)))
            .thenThrow(new ConexionException("donaciones", 409, "Ya existe un usuario con el email ana@mail.com", null));

        mvc.perform(post("/registro/entidad").with(csrf()).param("razonSocial", "Comedor").param("cuit", "30712345678")
                .param("tipoJuridico", "ONG").param("rubro", "Comedor").param("calle", "Corrientes 100").param("localidad", "CABA")
                .param("telefono", "1144445555").param("correo", "ana@mail.com")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Ya existe un usuario con el email ana@mail.com")))
            .andExpect(content().string(containsString("value=\"Comedor\"")));
    }

    @Test
    void logout_revocaLaSesionEnAutenticacion() throws Exception {
        UsuarioWeb usuario = usuario("ADMIN", false);

        mvc.perform(post("/logout").with(csrf()).with(authentication(autenticado(usuario))))
            .andExpect(redirectedUrl("/?salio"));

        verify(clienteAutenticacion).logout(usuario.getTokens());
    }

    @Test
    void restablecer_conElLinkDelMail_muestraElFormularioConElToken() throws Exception {
        mvc.perform(get("/restablecer-contrasena").param("token", "id.secreto"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("value=\"id.secreto\"")));
    }

    @Test
    void restablecer_guardaLaContrasenaYVaAlLogin() throws Exception {
        mvc.perform(post("/restablecer-contrasena").with(csrf()).param("token", "id.secreto")
                .param("contrasenaNueva", "NuevaClave123").param("confirmacion", "NuevaClave123"))
            .andExpect(redirectedUrl("/login"));

        verify(clienteAutenticacion).restablecerContrasena("id.secreto", "NuevaClave123");
    }

    @Test
    void restablecer_conContrasenasDistintas_noLlamaAAutenticacion() throws Exception {
        mvc.perform(post("/restablecer-contrasena").with(csrf()).param("token", "id.secreto")
                .param("contrasenaNueva", "NuevaClave123").param("confirmacion", "OtraClave123"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Las contraseñas no coinciden.")));

        verify(clienteAutenticacion, never()).restablecerContrasena(anyString(), anyString());
    }

    @Test
    void formularioSinCsrf_403() throws Exception {
        mvc.perform(post("/recuperar-contrasena").param("email", "ana@mail.com"))
            .andExpect(status().isForbidden());
    }

    private static UsuarioWeb usuario(String rol, boolean debeCambiar) {
        TokensSesion tokens = new TokensSesion("access", "refresh", Instant.now().plusSeconds(300),
            Instant.now().plusSeconds(1800));
        return new UsuarioWeb("u-1", "ana@mail.com", rol, null, null, debeCambiar, tokens);
    }

    private static UsernamePasswordAuthenticationToken autenticado(UsuarioWeb usuario) {
        return UsernamePasswordAuthenticationToken.authenticated(usuario, null,
            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol())));
    }
}
