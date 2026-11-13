package com.donatrack.cliente.publico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.donatrack.cliente.publico.api.dto.UsuarioDemo;
import com.donatrack.cliente.publico.vista.Toast;
import com.donatrack.cliente.publico.web.NavegacionPublica;

class AccesoTest extends PublicoMvcTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void loginTieneSsoYRecuperacionSinRegistroNiSelectorDeRol() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("autocomplete=\"username\"")))
                .andExpect(content().string(containsString("autocomplete=\"current-password\"")))
                .andExpect(content().string(containsString("href=\"/oauth2/authorization/keycloak\"")))
                .andExpect(content().string(containsString("aria-label=\"Continuar con Google\"")))
                .andExpect(content().string(containsString("inicio de sesión único (SSO)")))
                .andExpect(content().string(containsString("href=\"/recuperar-contrasena\"")))
                .andExpect(content().string(containsString("Usuarios de demostración")))
                .andExpect(content().string(not(containsString("name=\"rol\""))))
                .andExpect(content().string(not(containsString("href=\"/registro\""))));
    }

    @Test
    void loginVacioMuestraErroresPorCampo() throws Exception {
        mockMvc.perform(post("/login").param("email", "").param("contrasena", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ingresá tu correo electrónico.")))
                .andExpect(content().string(containsString("Ingresá tu contraseña.")))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")))
                .andExpect(content().string(containsString("aria-describedby=\"email-error\"")))
                .andExpect(content().string(containsString("id=\"email-error\"")))
                .andExpect(content().string(containsString("role=\"alert\"")));
    }

    @Test
    void loginConMailDesconocidoMuestraCredencialesIncorrectasYNoDevuelveLaContrasena() throws Exception {
        mockMvc.perform(post("/login").param("email", "alguien@mail.com").param("contrasena", "secreta123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Correo o contraseña incorrectos")))
                .andExpect(content().string(containsString("value=\"alguien@mail.com\"")))
                .andExpect(content().string(not(containsString("secreta123"))));
    }

    @Test
    void loginConUsuarioDemoGuardaLaSesionYRedirigeAlPanelDelRol() throws Exception {
        MvcResult resultado = mockMvc.perform(post("/login").param("email", "ana.perez@mail.com").param("contrasena", "cualquiera"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donante"))
                .andExpect(flash().attribute(Toast.ATRIBUTO, Toast.exito("Ingresaste como Ana Pérez (Donante)")))
                .andReturn();
        MockHttpSession sesion = (MockHttpSession) resultado.getRequest().getSession(false);
        assertThat(sesion).isNotNull();
        assertThat(sesion.getAttribute(NavegacionPublica.USUARIO_DEMO))
                .isEqualTo(new UsuarioDemo("ana.perez@mail.com", "Ana Pérez", "DONANTE"));

        mockMvc.perform(get("/").session(sesion))
                .andExpect(content().string(containsString("Ingresaste como <strong>Ana Pérez</strong>")))
                .andExpect(content().string(containsString("action=\"/logout-demo\"")))
                .andExpect(content().string(containsString("Ir a mi panel")))
                .andExpect(content().string(containsString("href=\"/donante\"")))
                .andExpect(content().string(containsString("Salir")));
    }

    @Test
    void losTresUsuariosDemoIngresan() throws Exception {
        String[][] casos = {
                {"ana.perez@mail.com", "/donante"},
                {"direccion@escuelarural10.edu.ar", "/entidad"},
                {"marcos.gil@donatrack.org", "/admin"}};
        for (String[] caso : casos) {
            mockMvc.perform(post("/login").param("email", caso[0]).param("contrasena", "x"))
                    .andExpect(redirectedUrl(caso[1]));
        }
    }

    @Test
    void salirCierraLaSesionDeDemostracion() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        sesion.setAttribute(NavegacionPublica.USUARIO_DEMO, new UsuarioDemo("ana.perez@mail.com", "Ana Pérez", "DONANTE"));
        mockMvc.perform(post("/logout-demo").session(sesion))
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute(Toast.ATRIBUTO, Toast.exito("Cerraste sesión")));
        assertThat(sesion.getAttribute(NavegacionPublica.USUARIO_DEMO)).isNull();
    }

    @Test
    void toastDeExitoUsaRoleStatusYSeCierraSolo() throws Exception {
        mockMvc.perform(get("/login").flashAttr(Toast.ATRIBUTO, Toast.exito("¡Listo! Creamos tu cuenta. Ya podés iniciar sesión")))
                .andExpect(content().string(containsString("role=\"status\" data-pub-autocierre=\"5000\"")))
                .andExpect(content().string(containsString("aria-label=\"Cerrar aviso\"")))
                .andExpect(content().string(containsString("¡Listo! Creamos tu cuenta. Ya podés iniciar sesión")));
    }

    @Test
    void recuperarContrasenaValidaYRespondeConMensajeNeutro() throws Exception {
        mockMvc.perform(post("/recuperar-contrasena").param("email", "no-es-un-mail"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ingresá un correo válido")))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")));
        mockMvc.perform(post("/recuperar-contrasena").param("email", ""))
                .andExpect(content().string(containsString("Ingresá el correo de tu cuenta.")));
        mockMvc.perform(post("/recuperar-contrasena").param("email", "quien.sea@mail.com"))
                .andExpect(redirectedUrl("/recuperar-contrasena"))
                .andExpect(flash().attribute("enviado", true))
                .andExpect(flash().attribute(Toast.ATRIBUTO,
                        Toast.info("Si el correo está registrado, te enviamos un enlace para restablecer la contraseña")));
        mockMvc.perform(get("/recuperar-contrasena").flashAttr("enviado", true))
                .andExpect(content().string(containsString("Revisá tu correo.")))
                .andExpect(content().string(containsString("Volver a iniciar sesión")));
    }

}
