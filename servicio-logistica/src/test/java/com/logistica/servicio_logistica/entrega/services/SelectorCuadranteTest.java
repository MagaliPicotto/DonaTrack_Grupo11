package com.logistica.servicio_logistica.entrega.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SelectorCuadranteTest {

    private static final double LATITUD = -34.639270110758616;
    private static final double LONGITUD = -58.52918047749428;

    private final SelectorCuadrante selector = new SelectorCuadrante();

    @Test
    void seleccionar_noreste_cuadrante1() {
        assertEquals(1, selector.seleccionarCuadrante(LATITUD + 0.1, LONGITUD + 0.1));
    }

    @Test
    void seleccionar_noroeste_cuadrante2() {
        assertEquals(2, selector.seleccionarCuadrante(LATITUD + 0.1, LONGITUD - 0.1));
    }

    @Test
    void seleccionar_sudoeste_cuadrante3() {
        assertEquals(3, selector.seleccionarCuadrante(LATITUD - 0.1, LONGITUD - 0.1));
    }

    @Test
    void seleccionar_sudeste_cuadrante4() {
        assertEquals(4, selector.seleccionarCuadrante(LATITUD - 0.1, LONGITUD + 0.1));
    }

    @Test
    void seleccionar_enLaReferencia_cuadrante1() {
        assertEquals(1, selector.seleccionarCuadrante(LATITUD, LONGITUD));
    }

    @Test
    void seleccionar_coordenadaNula_lanza() {
        assertThrows(IllegalArgumentException.class, () -> selector.seleccionarCuadrante(null, LONGITUD));
        assertThrows(IllegalArgumentException.class, () -> selector.seleccionarCuadrante(LATITUD, null));
    }
}
