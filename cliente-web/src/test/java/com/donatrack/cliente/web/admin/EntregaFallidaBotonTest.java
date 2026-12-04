package com.donatrack.cliente.web.admin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.donatrack.cliente.web.admin.AdminDatos.Donacion;

/** El botón "Entrega fallida" solo aparece con la donación en traslado (la que tiene una entrega en camino). */
class EntregaFallidaBotonTest {

    private static Donacion en(EstadoDonacion estado) {
        return new Donacion("id", "D-1", "Arroz", "Alimentos", "Arroz", "Ana", "d1", null, null, estado, null, null, null);
    }

    @Test
    void soloEnTraslado() {
        assertTrue(en(EstadoDonacion.EN_TRASLADO).admiteEntregaFallida());
        assertFalse(en(EstadoDonacion.LISTO_PARA_ENTREGAR).admiteEntregaFallida());
        assertFalse(en(EstadoDonacion.ASIGNADO).admiteEntregaFallida());
        assertFalse(en(EstadoDonacion.EN_DEPOSITO).admiteEntregaFallida());
    }
}
