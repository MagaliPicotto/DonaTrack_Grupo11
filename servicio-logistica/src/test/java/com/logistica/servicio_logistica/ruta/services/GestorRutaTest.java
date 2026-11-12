package com.logistica.servicio_logistica.ruta.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.entrega.repository.EntregaRepository;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.repository.RutaRepository;

class GestorRutaTest {

    private final EntregaRepository entregaRepository = mock(EntregaRepository.class);
    private final GestorRuta gestor = new GestorRuta(mock(RutaRepository.class), entregaRepository);

    @Test
    void iniciar_guardaPatenteEnCadaEntrega() {
        Entrega e1 = new Entrega(List.of(), null, 1);
        Entrega e2 = new Entrega(List.of(), null, 1);
        when(entregaRepository.findById("e1")).thenReturn(Optional.of(e1));
        when(entregaRepository.findById("e2")).thenReturn(Optional.of(e2));
        Ruta ruta = new Ruta("AB123CD", LocalDate.now(), List.of("e1", "e2"));

        gestor.iniciar(ruta);

        assertEquals("AB123CD", e1.getPatenteCamion());
        assertEquals("AB123CD", e2.getPatenteCamion());
        assertEquals(Estado.EN_TRASLADO, e1.getEstadoActual());
        assertEquals(Estado.EN_TRASLADO, e2.getEstadoActual());
        verify(entregaRepository).save(e1);
        verify(entregaRepository).save(e2);
    }
}
