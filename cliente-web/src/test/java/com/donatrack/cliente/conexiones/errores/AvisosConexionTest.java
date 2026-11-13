package com.donatrack.cliente.conexiones.errores;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.FlashMap;

class AvisosConexionTest {

    private MockHttpServletRequest request;

    @BeforeEach
    void preparar() {
        request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void limpiar() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void agregarGuardaLaListaEnElRequestYEnElFlashDeSalida() {
        FlashMap salida = new FlashMap();
        request.setAttribute(DispatcherServlet.OUTPUT_FLASH_MAP_ATTRIBUTE, salida);

        AvisosConexion.agregar("x");

        assertEquals(List.of("x"), request.getAttribute(AvisosConexion.ATRIBUTO));
        assertSame(request.getAttribute(AvisosConexion.ATRIBUTO), salida.get(AvisosConexion.ATRIBUTO_FLASH));
    }

    @Test
    void noRepiteMensajes() {
        AvisosConexion.agregar("x");
        AvisosConexion.agregar("x");

        assertEquals(List.of("x"), request.getAttribute(AvisosConexion.ATRIBUTO));
    }

    @Test
    void conservaElOrden() {
        AvisosConexion.agregar("a");
        AvisosConexion.agregar("b");

        assertEquals(List.of("a", "b"), request.getAttribute(AvisosConexion.ATRIBUTO));
    }

    @Test
    void sinRequestNoFalla() {
        RequestContextHolder.resetRequestAttributes();

        assertDoesNotThrow(() -> AvisosConexion.agregar("x"));
    }

    @Test
    void sinFlashMapGuardaSoloEnElRequest() {
        assertDoesNotThrow(() -> AvisosConexion.agregar("x"));

        assertEquals(List.of("x"), request.getAttribute(AvisosConexion.ATRIBUTO));
    }

}
