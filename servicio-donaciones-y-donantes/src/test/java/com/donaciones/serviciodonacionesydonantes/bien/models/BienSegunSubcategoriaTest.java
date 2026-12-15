package com.donaciones.serviciodonacionesydonantes.bien.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.DatoRequerido;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;

/** Lo que pide cada bien al donarse (vencimiento, estado o ninguno) lo decide su subcategoría. */
class BienSegunSubcategoriaTest {

    private static final LocalDate VENCE = LocalDate.of(2027, 1, 31);

    private static Subcategoria sub(String categoria, String nombre, DatoRequerido dato) {
        Subcategoria s = new Subcategoria(nombre, UnidadMedida.UNIDAD, dato);
        s.asignarCategoria(new Categoria(categoria));
        return s;
    }

    @Test
    void vencimiento_creaUnPerecederoConLaFecha() {
        Bien bien = Bien.para(sub("Alimentos", "Arroz", DatoRequerido.VENCIMIENTO), "Arroz 1 kg", 10f, VENCE, true);

        BienPerecedero perecedero = assertInstanceOf(BienPerecedero.class, bien);
        assertEquals(VENCE, perecedero.getFechaVencimiento());
    }

    @Test
    void vencimiento_sinFecha_esInvalido() {
        assertThrows(SolicitudInvalidaException.class,
            () -> Bien.para(sub("Alimentos", "Arroz", DatoRequerido.VENCIMIENTO), "Arroz", 10f, null, null));
    }

    @Test
    void estado_creaUnUsableConNuevoOUsado() {
        Bien bien = Bien.para(sub("Indumentaria", "Ropa", DatoRequerido.ESTADO), "Camperas", 3f, null, true);

        assertEquals(true, assertInstanceOf(BienUsable.class, bien).getUsado());
    }

    @Test
    void estado_sinIndicarNuevoOUsado_esInvalido() {
        assertThrows(SolicitudInvalidaException.class,
            () -> Bien.para(sub("Indumentaria", "Ropa", DatoRequerido.ESTADO), "Camperas", 3f, null, null));
    }

    @Test
    void ninguno_ignoraFechaYEstado() {
        Bien bien = Bien.para(sub("Higiene", "Jabón", DatoRequerido.NINGUNO), "Jabón", 5f, VENCE, false);

        assertNull(assertInstanceOf(BienUsable.class, bien).getUsado());
    }

    @Test
    void subcategoriaSinDato_alimentosPidenVencimientoYElRestoEstado() {
        assertEquals(DatoRequerido.VENCIMIENTO, sub("Alimentos", "Leche", null).getDatoRequerido());
        assertEquals(DatoRequerido.ESTADO, sub("Higiene", "Jabón", null).getDatoRequerido());
    }
}
