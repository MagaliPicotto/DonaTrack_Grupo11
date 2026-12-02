package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;

class DonacionResponseMapperTest {

    private final GestorAsignacion asignaciones = mock(GestorAsignacion.class);
    private final DonacionResponseMapper mapper = new DonacionResponseMapper(asignaciones);

    @Test
    void unaEntregaFallidaTraeSuMotivoSinPedirElHistorial() {
        when(asignaciones.buscarRealizada(any())).thenReturn(Optional.empty());
        DonacionIndependiente donacion = new DonacionIndependiente(UUID.randomUUID(), List.of(), null);
        donacion.adoptarEstadoPersistido(new EntregaFallida(LocalDateTime.now(), "Nadie respondió"));

        DonacionResponse respuesta = mapper.de(donacion);

        assertEquals("Nadie respondió", respuesta.motivoEntregaFallida());
        assertEquals("Nadie respondió", respuesta.sinNombreDonante().motivoEntregaFallida());
    }

    @Test
    void enLasDemasElMotivoVieneVacio() {
        when(asignaciones.buscarRealizada(any())).thenReturn(Optional.empty());
        DonacionIndependiente donacion = new DonacionIndependiente(UUID.randomUUID(), List.of(), null);

        assertNull(mapper.de(donacion).motivoEntregaFallida());
    }

    @Test
    void unaListaBuscaLasAsignacionesDeTodasJuntas() {
        DonacionIndependiente d1 = new DonacionIndependiente(UUID.randomUUID(), List.of(), null);
        DonacionIndependiente d2 = new DonacionIndependiente(UUID.randomUUID(), List.of(), null);
        DonacionIndependiente d3 = new DonacionIndependiente(UUID.randomUUID(), List.of(), null);
        when(asignaciones.buscarRealizadas(any())).thenReturn(java.util.Map.of());

        List<DonacionResponse> respuestas = mapper.de(List.of(d1, d2, d3));

        assertEquals(3, respuestas.size());
        // Una sola búsqueda para las tres, ninguna donación por donación.
        org.mockito.Mockito.verify(asignaciones, org.mockito.Mockito.times(1))
            .buscarRealizadas(List.of(d1.getId(), d2.getId(), d3.getId()));
        org.mockito.Mockito.verify(asignaciones, org.mockito.Mockito.never()).buscarRealizada(any());
    }

    @Test
    void unaListaVaciaNoConsultaNada() {
        assertEquals(List.of(), mapper.de(List.<DonacionIndependiente>of()));
        org.mockito.Mockito.verifyNoInteractions(asignaciones);
    }
}
