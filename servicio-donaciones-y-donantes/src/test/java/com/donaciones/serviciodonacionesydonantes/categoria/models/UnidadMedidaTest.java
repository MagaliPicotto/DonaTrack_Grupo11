package com.donaciones.serviciodonacionesydonantes.categoria.models;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UnidadMedidaTest {

    @Test
    void admiteCantidad_rechazaCantidadesNoPositivas() {
        assertFalse(UnidadMedida.LITRO.admiteCantidad(-2f));
        assertFalse(UnidadMedida.LITRO.admiteCantidad(0f));
    }

    @Test
    void admiteCantidad_rechazaFraccionesParaUnidad() {
        assertFalse(UnidadMedida.UNIDAD.admiteCantidad(0.5f));
        assertTrue(UnidadMedida.UNIDAD.admiteCantidad(2f));
    }

    @Test
    void admiteCantidad_permiteFraccionesParaUnidadesMedibles() {
        assertTrue(UnidadMedida.LITRO.admiteCantidad(0.5f));
    }
}
