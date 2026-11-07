package com.donaciones.serviciodonacionesydonantes.bien.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;

class BienTest {

    private final LocalDate vencimiento = LocalDate.of(2026, 12, 31);

    @Test
    void perecedero_guardaVencimientoYFotoNula() {
        BienPerecedero bien = new BienPerecedero(
            new Subcategoria("Alimentos", UnidadMedida.UNIDAD),
            "Arroz",
            1f,
            null,
            vencimiento
        );

        assertEquals("Arroz", bien.getDescripcion());
        assertEquals(1f, bien.getCantidad());
        assertNull(bien.getRutaFoto());
        assertEquals(vencimiento, bien.getFechaVencimiento());
    }

    @Test
    void usable_guardaUsadoYFotoNula() {
        BienUsable bien = new BienUsable(
            new Subcategoria("Muebles", UnidadMedida.UNIDAD),
            "Silla",
            1f,
            null,
            true
        );

        assertEquals("Silla", bien.getDescripcion());
        assertEquals(1f, bien.getCantidad());
        assertNull(bien.getRutaFoto());
        assertEquals(true, bien.getUsado());
    }

    @Test
    void litro_fraccion_acepta() {
        BienPerecedero bien = new BienPerecedero(
            new Subcategoria("Bebidas", UnidadMedida.LITRO),
            "Leche",
            0.5f,
            null,
            vencimiento
        );

        assertEquals(0.5f, bien.getCantidad());
    }

    @Test
    void cantidad_ceroNegativaOFraccionEnUnidad_rechaza() {
        Subcategoria unidad = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);

        assertThrows(IllegalArgumentException.class, () -> perecedero(unidad, 0f));
        assertThrows(IllegalArgumentException.class, () -> perecedero(unidad, -1f));
        assertThrows(IllegalArgumentException.class, () -> perecedero(unidad, 0.5f));
    }

    private BienPerecedero perecedero(Subcategoria subcategoria, float cantidad) {
        return new BienPerecedero(subcategoria, "Arroz", cantidad, null, vencimiento);
    }
}
