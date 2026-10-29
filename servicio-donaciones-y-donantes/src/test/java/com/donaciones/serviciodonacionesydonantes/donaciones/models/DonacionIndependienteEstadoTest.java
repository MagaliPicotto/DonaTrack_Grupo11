package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class DonacionIndependienteEstadoTest {

    private DonacionIndependiente nuevaDonacion() {
        return new DonacionIndependiente(UUID.randomUUID(), new ArrayList<>(), null);
    }

    @Test
    void alCrear_estadoActualEsEnDepositoYNoAsignado() {
        DonacionIndependiente donacion = nuevaDonacion();

        assertFalse(donacion.asignado());
        assertInstanceOf(EnDeposito.class, donacion.estadoActual());
        assertEquals(TipoEstadoDonacion.EN_DEPOSITO, donacion.getTipoEstadoDonacion());
        assertEquals(LocalDate.now(), donacion.getFechaUltimaModificacion());
    }

    @Test
    void entregaFallidaYRetorno_dejanAsignadoDespuesDelFallo() {
        DonacionIndependiente donacion = nuevaDonacion();
        ((EnDeposito) donacion.estadoActual()).asignar(donacion);
        ((Asignado) donacion.estadoActual()).planificarRuta(donacion);
        ((ListoParaEntregar) donacion.estadoActual()).iniciarTraslado(donacion);

        EntregaFallida fallida = (EntregaFallida) ((EnTraslado) donacion.estadoActual())
            .marcarEntregaFallida(donacion, "cerrado");
        fallida.retornarAsignado(donacion);

        assertInstanceOf(Asignado.class, donacion.estadoActual());
        assertEquals(TipoEstadoDonacion.ASIGNADO, donacion.getTipoEstadoDonacion());
        assertTrue(donacion.estadoActual().getFechaCambio().isAfter(fallida.getFechaCambio()));
    }
}