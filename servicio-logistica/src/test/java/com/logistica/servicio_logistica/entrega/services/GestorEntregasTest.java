package com.logistica.servicio_logistica.entrega.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.entrega.repository.EntregaRepository;

class GestorEntregasTest {

    private final EntregaRepository repository = mock(EntregaRepository.class);
    private final GestorEntregas gestor = new GestorEntregas(repository, mock(SelectorCuadrante.class));

    private Entrega entrega() {
        return new Entrega(List.of(), null, 1); // PENDIENTE
    }

    @Test
    void buscarPorEstadoActual_devuelveSoloLasQueTienenEseUltimoEstado() {
        Entrega noRecibida = entrega();
        noRecibida.iniciarTraslado("AA000AA");
        noRecibida.marcarComoNoRecibida();

        Entrega pendiente = entrega();

        Entrega pasoPorNoRecibidaYVolvioAPendiente = entrega();
        pasoPorNoRecibidaYVolvioAPendiente.iniciarTraslado("AA000AA");
        pasoPorNoRecibidaYVolvioAPendiente.marcarComoNoRecibida();
        pasoPorNoRecibidaYVolvioAPendiente.marcarComoPendiente();

        when(repository.findAll()).thenReturn(List.of(noRecibida, pendiente, pasoPorNoRecibidaYVolvioAPendiente));

        assertEquals(List.of(noRecibida), gestor.buscarPorEstadoActual(Estado.NO_RECIBIDA));
        assertEquals(List.of(pendiente, pasoPorNoRecibidaYVolvioAPendiente), gestor.buscarPorEstadoActual(Estado.PENDIENTE));
    }
}
