package com.logistica.servicio_logistica.entrega.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.entrega.models.EstadoEntrega;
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

    private Entrega entregaConFechaDeEstado(LocalDate fecha) {
        Entrega entrega = entrega();
        EstadoEntrega estadoInicial = entrega.getEstadosEntrega().get(0);
        Objects.requireNonNull(estadoInicial);
        ReflectionTestUtils.setField(estadoInicial, "fecha", fecha);
        return entrega;
    }

    @Test
    void buscarEntregaDeDonacion_variasEntregas_devuelveLaDeEstadoMasReciente() {
        UUID id = UUID.randomUUID();
        Entrega vieja = entregaConFechaDeEstado(LocalDate.of(2026, 1, 1));
        Entrega nueva = entregaConFechaDeEstado(LocalDate.of(2026, 2, 1));
        when(repository.findByCargaId(id)).thenReturn(List.of(nueva, vieja));

        assertEquals(nueva, gestor.buscarEntregaDeDonacion(id));
    }

    @Test
    void buscarEntregaDeDonacion_empateDeFecha_devuelveLaUltimaEncontrada() {
        UUID id = UUID.randomUUID();
        Entrega primera = entregaConFechaDeEstado(LocalDate.of(2026, 1, 1));
        Entrega segunda = entregaConFechaDeEstado(LocalDate.of(2026, 1, 1));
        when(repository.findByCargaId(id)).thenReturn(List.of(primera, segunda));

        assertEquals(segunda, gestor.buscarEntregaDeDonacion(id));
    }

    @Test
    void buscarEntregaDeDonacion_sinEntregas_devuelveNull() {
        UUID id = UUID.randomUUID();
        when(repository.findByCargaId(id)).thenReturn(List.of());

        assertNull(gestor.buscarEntregaDeDonacion(id));
    }
}
