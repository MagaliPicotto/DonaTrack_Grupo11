package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.bien.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.bien.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.bien.models.TipoBien;
import com.donaciones.serviciodonacionesydonantes.bien.models.Unidad;

class DonacionIndependienteEstadoTest {

    private DonacionIndependiente nuevaDonacion() {
        CriterioSegmentacion criterio = new CriterioSegmentacion(
            new Subcategoria("Alimentos", new Categoria("Categoria", TipoBien.PERECEDERO), Unidad.UNIDAD),
            LocalDate.of(2026, 12, 31),
            false
        );

        return new DonacionIndependiente(
            1,
            new ArrayList<>(),
            null,
            criterio,
            LocalDate.of(2026, 8, 15),
            null,
            new ArrayList<>()
        );
    }

    @Test
    void alCrear_estadoActualEsEnDepositoYNoAsignado() {
        DonacionIndependiente donacion = nuevaDonacion();

        assertFalse(donacion.asignado());
        assertEquals(1, donacion.getHistorialEstados().size());
        assertInstanceOf(EnDeposito.class, donacion.getHistorialEstados().get(0));
    }

    @Test
    void marcarAsignado_agregaEstadoYAsignadoRetornaTrue() {
        DonacionIndependiente donacion = nuevaDonacion();

        EstadoDonacion agregado = donacion.marcarAsignado();

        assertInstanceOf(Asignado.class, agregado);
        assertTrue(donacion.asignado());
        assertEquals(2, donacion.getHistorialEstados().size());
    }
}
