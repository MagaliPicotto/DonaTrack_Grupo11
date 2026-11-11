package com.donaciones.serviciodonacionesydonantes.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.donaciones.serviciodonacionesydonantes.donante.controllers.DonanteController;
import com.donaciones.serviciodonacionesydonantes.donante.jobs.ValidadorInactividad;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.donante.services.ImportacionDonantesService;
import com.donaciones.serviciodonacionesydonantes.persona.services.PersonaActualService;

@WebMvcTest(controllers = DonanteController.class)
@Import(SeguridadConfig.class)
class SeguridadConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DonanteService donanteService;
    @MockitoBean
    private ImportacionDonantesService importacionDonantesService;
    @MockitoBean
    private ValidadorInactividad validadorInactividad;
    @MockitoBean
    private PersonaActualService personaActualService;
    @MockitoBean
    private ClientRegistrationRepository registros;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void sinTokenResponde401() throws Exception {
        mockMvc.perform(get("/donantes")).andExpect(status().isUnauthorized());
    }

    @Test
    void conTokenAtiendeElPedido() throws Exception {
        when(donanteService.listar()).thenReturn(List.of());

        mockMvc.perform(get("/donantes").with(conRoles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void listarDonantesConRolDonanteResponde403() throws Exception {
        mockMvc.perform(get("/donantes").with(conRoles("DONANTE"))).andExpect(status().isForbidden());
    }

    @Test
    void endpointDeJobConRolDonanteResponde403() throws Exception {
        mockMvc.perform(post("/donantes/validar-inactividad").with(conRoles("DONANTE")))
            .andExpect(status().isForbidden());
    }

    @Test
    void endpointDeJobConRolServicioSeEjecuta() throws Exception {
        mockMvc.perform(post("/donantes/validar-inactividad").with(conRoles("SERVICIO")))
            .andExpect(status().isOk());

        verify(validadorInactividad).validarDonantes();
    }

    @Test
    void swaggerEsPublicoYElRestoNo() {
        assertTrue(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("/api/swagger-ui/index.html")));
        assertTrue(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("/api/v3/api-docs/swagger-config")));
        assertFalse(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("/api/donantes")));
    }

    /** Token como los de Keycloak, con los roles convertidos igual que en producción. */
    private static JwtRequestPostProcessor conRoles(String... roles) {
        return jwt()
            .jwt(token -> token.claim("realm_access", Map.of("roles", List.of(roles))))
            .authorities(SeguridadConfig::rolesDelRealm);
    }

    private static MockHttpServletRequest pedido(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
        request.setServletPath("/api");
        request.setPathInfo(uri.substring("/api".length()));
        return request;
    }
}
