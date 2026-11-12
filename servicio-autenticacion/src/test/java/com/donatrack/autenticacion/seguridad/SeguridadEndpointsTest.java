package com.donatrack.autenticacion.seguridad;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.donatrack.autenticacion.admin.controller.AdminController;
import com.donatrack.autenticacion.admin.service.GestorAdmins;
import com.donatrack.autenticacion.config.ServiciosProperties;
import com.donatrack.autenticacion.tokens.controller.TokenController;
import com.donatrack.autenticacion.tokens.service.ValidadorTokens;

@WebMvcTest(controllers = {AdminController.class, TokenController.class})
@Import(SeguridadConfig.class)
@EnableConfigurationProperties(ServiciosProperties.class)
@TestPropertySource(properties = {"app.servicios.token-interno=interno", "spring.mvc.servlet.path=/api"})
class SeguridadEndpointsTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ValidadorTokens validadorTokens;

    @MockitoBean
    private GestorAdmins gestorAdmins;

    @Test
    void sinToken_401() throws Exception {
        mvc.perform(get("/api/admins").servletPath("/api")).andExpect(status().isUnauthorized());
    }

    @Test
    void donanteNoPuedeListarAdmins_403() throws Exception {
        when(validadorTokens.validar("jwt-donante"))
            .thenReturn(new ResultadoValidacion(true, "u-1", "ana@mail.com", "DONANTE"));

        mvc.perform(get("/api/admins").servletPath("/api").header("Authorization", "Bearer jwt-donante"))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminListaAdmins_200() throws Exception {
        when(validadorTokens.validar("jwt-admin"))
            .thenReturn(new ResultadoValidacion(true, "u-2", "admin@donatrack.com", "ADMIN"));
        when(gestorAdmins.listar()).thenReturn(List.of());

        mvc.perform(get("/api/admins").servletPath("/api").header("Authorization", "Bearer jwt-admin"))
            .andExpect(status().isOk());
    }

    @Test
    void validacionDeTokens_soloConTokenInterno() throws Exception {
        when(validadorTokens.validar(any())).thenReturn(new ResultadoValidacion(true, "u-1", "ana@mail.com", "ADMIN"));
        String cuerpo = "{\"token\":\"jwt\"}";

        mvc.perform(post("/api/tokens/validacion").servletPath("/api").header("Authorization", "Bearer interno")
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.activo").value(true))
            .andExpect(jsonPath("$.rol").value("ADMIN"));

        mvc.perform(post("/api/tokens/validacion").servletPath("/api").header("Authorization", "Bearer jwt")
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
            .andExpect(status().isForbidden());
    }
}
