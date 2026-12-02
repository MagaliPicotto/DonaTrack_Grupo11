package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionPosibleRepositoryEnMemoria;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepositoryEnMemoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;

/** Asignaciones de varias donaciones de una vez (para armar los listados sin una consulta por donación). */
class AsignacionesEnLoteTest {

    private final AsignacionRepositoryEnMemoria realizadas = new AsignacionRepositoryEnMemoria();
    private final GestorAsignacion gestor = new GestorAsignacion(new AsignacionPosibleRepositoryEnMemoria(), realizadas,
            mock(GestorDonaciones.class), mock(AvisadorAsignacion.class));

    private Asignacion asignacion(UUID idDonacion, LocalDateTime fecha) {
        DonacionIndependiente donacion = mock(DonacionIndependiente.class);
        when(donacion.getId()).thenReturn(idDonacion);
        Asignacion asignacion = mock(Asignacion.class);
        when(asignacion.getDonacion()).thenReturn(donacion);
        when(asignacion.getFecha()).thenReturn(fecha);
        realizadas.guardar(asignacion);
        return asignacion;
    }

    @Test
    void devuelveLaAsignacionDeCadaDonacion() {
        UUID d1 = UUID.randomUUID();
        UUID d2 = UUID.randomUUID();
        UUID sinAsignar = UUID.randomUUID();
        Asignacion a1 = asignacion(d1, LocalDateTime.of(2026, 11, 1, 10, 0));
        Asignacion a2 = asignacion(d2, LocalDateTime.of(2026, 11, 2, 10, 0));
        asignacion(UUID.randomUUID(), LocalDateTime.of(2026, 11, 3, 10, 0)); // de otra donación, no se pide

        Map<UUID, Asignacion> porDonacion = gestor.buscarRealizadas(List.of(d1, d2, sinAsignar));

        assertEquals(2, porDonacion.size());
        assertSame(a1, porDonacion.get(d1));
        assertSame(a2, porDonacion.get(d2));
        assertFalse(porDonacion.containsKey(sinAsignar));
    }

    @Test
    void siSeAsignoMasDeUnaVezQuedaLaMasReciente() {
        UUID donacion = UUID.randomUUID();
        asignacion(donacion, LocalDateTime.of(2026, 11, 1, 10, 0));
        Asignacion reasignada = asignacion(donacion, LocalDateTime.of(2026, 11, 20, 9, 0));

        assertSame(reasignada, gestor.buscarRealizadas(List.of(donacion)).get(donacion));
    }
}
