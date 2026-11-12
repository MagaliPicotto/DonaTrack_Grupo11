package com.logistica.servicio_logistica.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class FiltroTokenInternoTest {

    private final FiltroTokenInterno filtro = new FiltroTokenInterno("interno");

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void conElTokenInterno_quedaAutenticadoComoServicio() throws Exception {
        filtrar("Bearer interno");

        assertEquals("ROLE_SERVICIO",
            SecurityContextHolder.getContext().getAuthentication().getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void conOtroToken_quedaAnonimo() throws Exception {
        filtrar("Bearer jwt-de-un-usuario");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private void filtrar(String autorizacion) throws Exception {
        MockHttpServletRequest pedido = new MockHttpServletRequest("GET", "/api/disponible");
        pedido.addHeader("Authorization", autorizacion);
        filtro.doFilter(pedido, new MockHttpServletResponse(), new MockFilterChain());
    }
}
