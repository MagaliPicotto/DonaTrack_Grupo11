package com.donatrack.incentivos.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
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

import com.donatrack.incentivos.misiones.controller.MisionesAdminController;
import com.donatrack.incentivos.misiones.service.GestorMisionesService;

@WebMvcTest(controllers = MisionesAdminController.class)
@Import(SeguridadConfig.class)
class SeguridadConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GestorMisionesService gestorMisionesService;
    @MockitoBean
    private ClientRegistrationRepository registros;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void sinTokenResponde401() throws Exception {
        mockMvc.perform(post("/misiones/actualizar-progreso-periodico")).andExpect(status().isUnauthorized());
    }

    @Test
    void endpointDeJobConRolDonanteResponde403() throws Exception {
        mockMvc.perform(post("/misiones/actualizar-progreso-periodico").with(conRoles("DONANTE")))
            .andExpect(status().isForbidden());
    }

    @Test
    void endpointDeJobConRolServicioSeEjecuta() throws Exception {
        mockMvc.perform(post("/misiones/actualizar-progreso-periodico").with(conRoles("SERVICIO")))
            .andExpect(status().isOk());

        verify(gestorMisionesService).actualizarProgresoMisionesPeriodico();
    }

    @Test
    void lasRutasDeN8nEInstagramNoPidenToken() {
        assertTrue(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("POST", "/api/difusiones/12/imagen")));
        assertTrue(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("POST", "/api/difusiones/callback-publicacion")));
        assertTrue(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("GET", "/api/difusiones/imagenes/hito-12.png")));
        assertTrue(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("GET", "/api/swagger-ui/index.html")));
        // Si el controller falla, el error se reenvía acá: sin esto, un pedido sin token recibiría 401.
        assertTrue(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("GET", "/api/error")));
    }

    @Test
    void elRestoDeLasRutasPideToken() {
        assertFalse(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("GET", "/api/difusiones")));
        assertFalse(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("GET", "/api/ranking")));
        assertFalse(SeguridadConfig.RUTAS_PUBLICAS.matches(pedido("DELETE", "/api/difusiones/imagenes/hito-12.png")));
    }

    /** Token como los de Keycloak, con los roles convertidos igual que en producción. */
    private static JwtRequestPostProcessor conRoles(String... roles) {
        return jwt()
            .jwt(token -> token.claim("realm_access", Map.of("roles", List.of(roles))))
            .authorities(SeguridadConfig::rolesDelRealm);
    }

    private static MockHttpServletRequest pedido(String metodo, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest(metodo, uri);
        request.setServletPath("/api");
        request.setPathInfo(uri.substring("/api".length()));
        return request;
    }
}
