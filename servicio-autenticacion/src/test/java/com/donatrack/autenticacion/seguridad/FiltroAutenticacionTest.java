package com.donatrack.autenticacion.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class FiltroAutenticacionTest {

    private static final String TOKEN_INTERNO = "secreto-de-prueba";

    private final ValidadorTokensUsuario validador = mock(ValidadorTokensUsuario.class);
    private final FiltroAutenticacion filtro = new FiltroAutenticacion(TOKEN_INTERNO, validador);

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tokenInterno_autenticaComoServicioSinValidarEnAutenticacion() throws Exception {
        MockHttpServletResponse respuesta = filtrar("Bearer " + TOKEN_INTERNO);

        assertEquals(200, respuesta.getStatus());
        assertEquals(UsuarioAutenticado.SERVICIO, UsuarioActual.obtener());
        verify(validador, never()).validar(TOKEN_INTERNO);
    }

    @Test
    void tokenDeUsuarioActivo_autenticaConSuRol() throws Exception {
        when(validador.validar("jwt")).thenReturn(new ResultadoValidacion(true, "u-1", "ana@mail.com", "DONANTE"));

        filtrar("Bearer jwt");

        assertEquals("u-1", UsuarioActual.obtener().idUsuario());
        assertEquals("ROLE_DONANTE",
            SecurityContextHolder.getContext().getAuthentication().getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void tokenInactivo_401() throws Exception {
        when(validador.validar("vencido")).thenReturn(ResultadoValidacion.inactivo());

        assertEquals(401, filtrar("Bearer vencido").getStatus());
        assertNull(UsuarioActual.obtener());
    }

    @Test
    void siNoSePuedeValidar_503() throws Exception {
        when(validador.validar("jwt")).thenThrow(new RuntimeException("Keycloak caído"));

        assertEquals(503, filtrar("Bearer jwt").getStatus());
    }

    @Test
    void sinToken_sigueComoAnonimo() throws Exception {
        MockHttpServletResponse respuesta = filtrar(null);

        assertEquals(200, respuesta.getStatus());
        assertNull(UsuarioActual.obtener());
    }

    private MockHttpServletResponse filtrar(String autorizacion) throws Exception {
        MockHttpServletRequest pedido = new MockHttpServletRequest("GET", "/api/me");
        if (autorizacion != null) {
            pedido.addHeader("Authorization", autorizacion);
        }
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(pedido, respuesta, new MockFilterChain());
        return respuesta;
    }
}
