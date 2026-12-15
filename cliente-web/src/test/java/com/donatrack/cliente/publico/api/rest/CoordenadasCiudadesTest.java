package com.donatrack.cliente.publico.api.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CoordenadasCiudadesTest {

    @Test
    void ubicaLasCiudadesDelAmbaSinImportarTildesNiMayusculas() {
        var lanus = CoordenadasCiudades.de("Lanús").orElseThrow();
        assertEquals(-34.70, lanus.latitud(), 0.05);
        assertEquals(-58.39, lanus.longitud(), 0.05);
        assertTrue(CoordenadasCiudades.de("Vicente López").isPresent());
        assertTrue(CoordenadasCiudades.de("San Miguel").isPresent());
        assertTrue(CoordenadasCiudades.de("Tres de Febrero").isPresent());
    }

    @Test
    void unaCiudadDesconocidaNoSeUbica() {
        assertTrue(CoordenadasCiudades.de("Ushuaia").isEmpty());
    }
}
