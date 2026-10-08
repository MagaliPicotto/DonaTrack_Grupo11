package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.time.LocalDate;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

class DonacionIndependienteEstadoTest {

    private DonacionIndependiente nuevaDonacion() {
        return new DonacionIndependiente(
            1,
            new ArrayList<>(),
            null,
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
}
