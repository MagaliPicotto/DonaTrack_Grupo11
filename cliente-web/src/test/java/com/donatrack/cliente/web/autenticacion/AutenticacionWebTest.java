package com.donatrack.cliente.web.autenticacion;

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

    @Test
    void registroDonante_armaLosDatosYLlamaADonaciones() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf())
                .param("nombre", "Ana").param("apellido", "Pérez").param("genero", "FEMENINO")
                .param("tipoDocumento", "DNI").param("documento", "40111222").param("email", "ana@mail.com")
                .param("calle", "Av. Callao").param("numero", "500").param("ciudad", "CABA").param("provincia", "Buenos Aires")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(redirectedUrl("/login"));

        verify(donacionesSinAviso).postRequest(eq("/registro/donantes"), org.mockito.ArgumentMatchers.isNull(),
            argThat(cuerpo -> cuerpo instanceof java.util.Map<?, ?> m && "UnaClave123".equals(m.get("contrasena"))
                && m.get("datos") instanceof java.util.Map<?, ?> d && "HUMANA".equals(d.get("tipoPersona")) && d.containsKey("personaGenerica")),
            eq(Object.class));
    }

    @Test
    void registroDonante_tienePestanasDePersonaHumanaYJuridica() throws Exception {
        mvc.perform(get("/registro/donante"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("href=\"/registro/donante?tipo=juridica\"")))
            .andExpect(content().string(containsString("Tus datos")));

        mvc.perform(get("/registro/donante").param("tipo", "juridica"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Datos de la organización")))
            .andExpect(content().string(containsString("name=\"razonSocial\"")))
            .andExpect(content().string(containsString("Representante")))
            .andExpect(content().string(containsString("name=\"correoRepresentante\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Tus datos"))));
    }

    @Test
    void registroDonanteJuridica_armaLosDatosConCuitYLlamaADonaciones() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf())
                .param("tipo", "juridica").param("razonSocial", "Alimentos del Sur SA").param("tipoJuridico", "EMPRESA")
                .param("rubro", "Alimentos").param("cuit", "30-71234567-8").param("email", "contacto@sur.com")
                .param("calle", "Av. Callao").param("numero", "500").param("ciudad", "CABA").param("provincia", "Buenos Aires")
                .param("nombre", "Laura").param("apellido", "Gómez").param("tipoDocumento", "DNI").param("documento", "30111222")
                .param("fechaNacimiento", "1985-04-02").param("correoRepresentante", "laura@sur.com")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(redirectedUrl("/login"));

        verify(donacionesSinAviso).postRequest(eq("/registro/donantes"), org.mockito.ArgumentMatchers.isNull(),
            argThat(cuerpo -> cuerpo instanceof java.util.Map<?, ?> m
                && m.get("datos") instanceof java.util.Map<?, ?> d && "JURIDICA".equals(d.get("tipoPersona"))
                && d.get("personaJuridica") instanceof java.util.Map<?, ?> jr
                && jr.get("representantes") instanceof java.util.List<?> reps && reps.size() == 1
                && reps.get(0) instanceof java.util.Map<?, ?> rep && "Laura".equals(rep.get("nombre"))
                && "Gómez".equals(rep.get("apellido")) && "laura@sur.com".equals(rep.get("correo"))
                && "1985-04-02".equals(rep.get("fechaNacimiento")) && !rep.containsKey("cargo")
                && rep.get("documento") instanceof java.util.Map<?, ?> dr && "30111222".equals(dr.get("detalle"))
                && d.get("personaJuridica") instanceof java.util.Map<?, ?> j && "Alimentos del Sur SA".equals(j.get("razonSocial"))
                && "EMPRESA".equals(j.get("tipoJuridico"))
                && d.get("personaGenerica") instanceof java.util.Map<?, ?> g && g.get("documento") instanceof java.util.Map<?, ?> doc
                && "CUIT".equals(doc.get("tipo")) && "30-71234567-8".equals(doc.get("detalle"))),
            eq(Object.class));
    }

    @Test
    void registroDonanteJuridica_sinTipoDeOrganizacion_muestraElErrorSinLlamarAlServicio() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf())
                .param("tipo", "juridica").param("razonSocial", "Alimentos del Sur SA").param("cuit", "30712345678")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Elegí el tipo de organización.")))
            .andExpect(content().string(containsString("Datos de la organización")));

        verify(donacionesSinAviso, never()).postRequest(anyString(), any(), any(), any(Class.class));
    }

    @Test
    void registroDonanteJuridica_sinRepresentante_muestraElErrorSinLlamarAlServicio() throws Exception {
        mvc.perform(post("/registro/donante").with(csrf())
                .param("tipo", "juridica").param("razonSocial", "Alimentos del Sur SA").param("tipoJuridico", "EMPRESA")
                .param("cuit", "30712345678").param("nombre", "Laura")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Completá nombre, apellido y documento del representante.")));

        verify(donacionesSinAviso, never()).postRequest(anyString(), any(), any(), any(Class.class));
    }

    @Test
    void registro_contrasenasDistintas_muestraElErrorSinLlamarAlServicio() throws Exception {
        mvc.perform(post("/registro/entidad").with(csrf()).param("razonSocial", "Comedor")
                .param("contrasena", "UnaClave123").param("confirmacion", "OtraClave123"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Las contraseñas no coinciden.")));

        verify(donacionesSinAviso, never()).postRequest(anyString(), any(), any(), any(Class.class));
    }

    @Test
    void registro_errorDelServicio_seMuestraAlUsuario() throws Exception {
        when(donacionesSinAviso.postRequest(anyString(), any(), any(), any(Class.class)))
            .thenThrow(new ConexionException("donaciones", 409, "Ya existe un usuario con el email ana@mail.com", null));

        mvc.perform(post("/registro/entidad").with(csrf()).param("razonSocial", "Comedor").param("email", "ana@mail.com")
                .param("contrasena", "UnaClave123").param("confirmacion", "UnaClave123"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Ya existe un usuario con el email ana@mail.com")));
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
