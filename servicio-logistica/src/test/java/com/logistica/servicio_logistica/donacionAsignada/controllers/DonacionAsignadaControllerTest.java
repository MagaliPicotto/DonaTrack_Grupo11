package com.logistica.servicio_logistica.donacionAsignada.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.logistica.servicio_logistica.donacionAsignada.jobs.inicializadorCargaDonaciones;
import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;

class DonacionAsignadaControllerTest {

    private final GestorEntregas gestorEntregas = mock(GestorEntregas.class);
    private final DonacionAsignadaController controller = new DonacionAsignadaController(
        mock(GestorDonaciones.class), gestorEntregas, mock(inicializadorCargaDonaciones.class),
        mock(com.logistica.servicio_logistica.ruta.services.GestorRuta.class));

    @Test
    void seguimiento_devuelveEstadoYPatente() {
        UUID id = UUID.randomUUID();
        Entrega entrega = new Entrega(List.of(), null, 1);
        entrega.iniciarTraslado("AB123CD");
        when(gestorEntregas.buscarEntregaDeDonacion(id)).thenReturn(entrega);

        var respuesta = controller.obtenerSeguimiento(id);
        var body = Objects.requireNonNull(respuesta.getBody());

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(id, body.idDonacion());
        assertEquals(Estado.EN_TRASLADO, body.estado());
        assertEquals("AB123CD", body.patenteCamion());
    }

    @Test
    void seguimiento_entregaPendiente_patenteNull() {
        UUID id = UUID.randomUUID();
        when(gestorEntregas.buscarEntregaDeDonacion(id)).thenReturn(new Entrega(List.of(), null, 1));

        var respuesta = controller.obtenerSeguimiento(id);
        var body = Objects.requireNonNull(respuesta.getBody());

        assertEquals(Estado.PENDIENTE, body.estado());
        assertNull(body.patenteCamion());
    }

    @Test
    void listasParaEntrega_soloLasEnrutadasQueTodaviaNoSalieron() {
        UUID pendiente = UUID.randomUUID();
        UUID enTraslado = UUID.randomUUID();
        Entrega entregaPendiente = new Entrega(List.of(donacionAsignada(pendiente)), null, 1);
        Entrega entregaEnTraslado = new Entrega(List.of(donacionAsignada(enTraslado)), null, 1);
        entregaEnTraslado.iniciarTraslado("AB123CD");
        when(gestorEntregas.buscarEntregasEnrutadas()).thenReturn(List.of(entregaPendiente, entregaEnTraslado));

        assertEquals(List.of(pendiente), controller.buscarDonacionesListasParaEntrega().getBody());
    }

    private static DonacionAsignada donacionAsignada(UUID id) {
        DonacionAsignada donacion = new DonacionAsignada();
        donacion.setId(id);
        return donacion;
    }

    @Test
    void seguimiento_donacionSinEntrega_responde404() {
        UUID id = UUID.randomUUID();
        when(gestorEntregas.buscarEntregaDeDonacion(id)).thenReturn(null);

        assertEquals(HttpStatus.NOT_FOUND, controller.obtenerSeguimiento(id).getStatusCode());
    }
}
