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
    void alta_quedaEnDeposito() {
        DonacionIndependiente donacion = nuevaDonacion();

        assertFalse(donacion.asignado());
        assertInstanceOf(EnDeposito.class, donacion.estadoActual());
        assertEquals(TipoEstadoDonacion.EN_DEPOSITO, donacion.getTipoEstadoDonacion());
        assertEquals(LocalDate.now(), donacion.getFechaUltimaModificacion());
    }

    @Test
    void entregaFallida_vuelveAAsignado() {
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

    @Test
    void asignar_pasaAAsignado() {
        DonacionIndependiente donacion = nuevaDonacion();

        ((EnDeposito) donacion.estadoActual()).asignar(donacion);

        assertTrue(donacion.asignado());
        assertInstanceOf(Asignado.class, donacion.estadoActual());
        assertEquals(TipoEstadoDonacion.ASIGNADO, donacion.getTipoEstadoDonacion());
    }

    @Test
    void planificarRuta_pasaAListoParaEntregar() {
        DonacionIndependiente donacion = nuevaDonacion();
        ((EnDeposito) donacion.estadoActual()).asignar(donacion);

        ((Asignado) donacion.estadoActual()).planificarRuta(donacion);

        assertInstanceOf(ListoParaEntregar.class, donacion.estadoActual());
        assertEquals(TipoEstadoDonacion.LISTO_PARA_ENTREGAR, donacion.getTipoEstadoDonacion());
    }

    @Test
    void iniciarTraslado_pasaAEnTraslado() {
        DonacionIndependiente donacion = nuevaDonacion();
        ((EnDeposito) donacion.estadoActual()).asignar(donacion);
        ((Asignado) donacion.estadoActual()).planificarRuta(donacion);

        ((ListoParaEntregar) donacion.estadoActual()).iniciarTraslado(donacion);

        assertInstanceOf(EnTraslado.class, donacion.estadoActual());
        assertEquals(TipoEstadoDonacion.EN_TRASLADO, donacion.getTipoEstadoDonacion());
    }

    @Test
    void confirmarEntrega_pasaAEntregadoYGuardaLaPatente() {
        DonacionIndependiente donacion = nuevaDonacion();
        ((EnDeposito) donacion.estadoActual()).asignar(donacion);
        ((Asignado) donacion.estadoActual()).planificarRuta(donacion);
        ((ListoParaEntregar) donacion.estadoActual()).iniciarTraslado(donacion);

        ((EnTraslado) donacion.estadoActual()).confirmarEntrega(donacion, "AB123CD");

        assertInstanceOf(Entregado.class, donacion.estadoActual());
        assertEquals("AB123CD", ((Entregado) donacion.estadoActual()).getCamion());
        assertEquals(TipoEstadoDonacion.ENTREGADO, donacion.getTipoEstadoDonacion());
    }

    @Test
    void entregaFallida_guardaLaJustificacion() {
        DonacionIndependiente donacion = nuevaDonacion();
        ((EnDeposito) donacion.estadoActual()).asignar(donacion);
        ((Asignado) donacion.estadoActual()).planificarRuta(donacion);
        ((ListoParaEntregar) donacion.estadoActual()).iniciarTraslado(donacion);

        ((EnTraslado) donacion.estadoActual()).marcarEntregaFallida(donacion, "cerrado");

        assertInstanceOf(EntregaFallida.class, donacion.estadoActual());
        assertEquals("cerrado", ((EntregaFallida) donacion.estadoActual()).getJustificacion());
        assertEquals(TipoEstadoDonacion.ENTREGA_FALLIDA, donacion.getTipoEstadoDonacion());
    }

    @Test
    void marcarVencida_pasaAVencido() {
        DonacionIndependiente donacion = nuevaDonacion();

        ((EnDeposito) donacion.estadoActual()).marcarVencido(donacion);

        assertInstanceOf(Vencido.class, donacion.estadoActual());
        assertEquals(TipoEstadoDonacion.VENCIDO, donacion.getTipoEstadoDonacion());
    }
}