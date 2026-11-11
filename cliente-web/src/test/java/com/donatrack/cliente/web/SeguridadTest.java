package com.donatrack.cliente.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import com.donatrack.cliente.config.SeguridadConfig;

@WebMvcTest(controllers = InicioController.class)
@Import({ThymeleafAutoConfiguration.class, SeguridadConfig.class})
class SeguridadTest {

    private static final String AUTH_KEYCLOAK = "http://localhost:8180/realms/donatrack/protocol/openid-connect";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void invitadoVeLosBotonesDeIngresoYRegistro() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/oauth2/authorization/keycloak\"")))
                .andExpect(content().string(containsString("href=\"/oauth2/authorization/keycloak?registro=\"")))
                .andExpect(content().string(not(containsString("Cerrar sesión"))));
    }

    @Test
    void usuarioLogueadoVeSuNombreYPuedeCerrarSesion() throws Exception {
        mockMvc.perform(get("/").with(oidcLogin().idToken(token -> token.claim("name", "Ana Pérez"))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Pérez")))
                .andExpect(content().string(containsString("action=\"/logout\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(not(containsString("Iniciar Sesión"))));
    }

    @Test
    void paginaPrivadaSinSesionRedirigeAlLogin() throws Exception {
        mockMvc.perform(get("/mis-donaciones"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/oauth2/authorization/keycloak"));
    }

    @Test
    void loginRedirigeAKeycloak() throws Exception {
        mockMvc.perform(get(SeguridadConfig.URL_LOGIN))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith(AUTH_KEYCLOAK + "/auth?")));
    }

    @Test
    void registroRedirigeAlFormularioDeAltaDeKeycloak() throws Exception {
        mockMvc.perform(get(SeguridadConfig.URL_LOGIN).param("registro", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", startsWith(AUTH_KEYCLOAK + "/registrations?")))
                .andExpect(header().string("Location", containsString("client_id=cliente-web")));
    }
}
