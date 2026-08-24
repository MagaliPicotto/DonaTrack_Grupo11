package com.donaciones.serviciodonacionesydonantes.categoria.models;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SubcategoriaCompararConTest {

    @Test
    void compararCon_mismoNombreYMismaUnidad_retornaTrue() {
        Subcategoria alimentos1 = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);
        Subcategoria alimentos2 = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);

        assertTrue(alimentos1.compararCon(alimentos2));
    }

    @Test
    void compararCon_distintoNombre_retornaFalse() {
        Subcategoria alimentos = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);
        Subcategoria lacteos = new Subcategoria("Lacteos", UnidadMedida.UNIDAD);

        assertFalse(alimentos.compararCon(lacteos));
    }

    @Test
    void compararCon_distintaUnidad_retornaFalse() {
        Subcategoria enUnidades = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);
        Subcategoria enGramos = new Subcategoria("Alimentos", UnidadMedida.GRAMO);

        assertFalse(enUnidades.compararCon(enGramos));
    }
}
