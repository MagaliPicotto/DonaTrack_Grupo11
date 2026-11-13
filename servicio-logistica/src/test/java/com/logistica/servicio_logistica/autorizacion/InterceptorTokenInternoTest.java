package com.logistica.servicio_logistica.autorizacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class InterceptorTokenInternoTest {

    private final InterceptorTokenInterno interceptor = new InterceptorTokenInterno("secreto");

    @Test
    void conElTokenInterno_pasa() throws Exception {
        MockHttpServletRequest pedido = new MockHttpServletRequest();
        pedido.addHeader("Authorization", "Bearer secreto");

        assertTrue(interceptor.preHandle(pedido, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void sinToken_401() throws Exception {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(new MockHttpServletRequest(), respuesta, new Object()));
        assertEquals(401, respuesta.getStatus());
    }

    @Test
    void conOtroToken_401() throws Exception {
        MockHttpServletRequest pedido = new MockHttpServletRequest();
        pedido.addHeader("Authorization", "Bearer token-de-un-usuario");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(pedido, respuesta, new Object()));
        assertEquals(401, respuesta.getStatus());
    }
}
