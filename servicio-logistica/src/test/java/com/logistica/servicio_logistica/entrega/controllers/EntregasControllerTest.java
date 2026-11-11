package com.logistica.servicio_logistica.entrega.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.logistica.servicio_logistica.entrega.dto.EntregaRecibidaDto;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;

class EntregasControllerTest {

    private final GestorEntregas gestor = mock(GestorEntregas.class);
    private final EntregasController controller = new EntregasController(gestor);

    private Entrega entregaEnTraslado() {
        Entrega entrega = new Entrega(List.of(), null, 1);
        entrega.iniciarTraslado();
        return entrega;
    }

    @Test
    void recibida_sinBody_confirmaYResponde200() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        var respuesta = controller.confirmarEntrega("e1", null);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(Estado.ENTREGADA, entrega.getEstadoActual());
        assertTrue(entrega.getFotos().isEmpty());
        verify(gestor).guardarEntrega(entrega);
    }

    @Test
    void recibida_conFoto_laAgregaALista() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        controller.confirmarEntrega("e1", new EntregaRecibidaDto("a.jpg"));

        assertEquals(List.of("a.jpg"), entrega.getFotos());
    }

    @Test
    void recibida_entregaInexistente_responde404() {
        when(gestor.buscarEntregaPorId("e1")).thenReturn(null);

        var respuesta = controller.confirmarEntrega("e1", null);

        assertEquals(HttpStatus.NOT_FOUND, respuesta.getStatusCode());
        verify(gestor, never()).guardarEntrega(any());
    }

    @Test
    void recibida_entregaNoEnTraslado_responde409_yNoGuarda() {
        Entrega entrega = new Entrega(List.of(), null, 1); // PENDIENTE
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        var respuesta = controller.confirmarEntrega("e1", null);

        assertEquals(HttpStatus.CONFLICT, respuesta.getStatusCode());
        assertEquals(Estado.PENDIENTE, entrega.getEstadoActual());
        verify(gestor, never()).guardarEntrega(any());
    }
}
