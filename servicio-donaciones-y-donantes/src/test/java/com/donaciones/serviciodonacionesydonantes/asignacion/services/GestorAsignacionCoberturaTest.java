package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionPosibleRepositoryEnMemoria;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepositoryEnMemoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;

class GestorAsignacionCoberturaTest {
    private static final Subcategoria LECHE = new Subcategoria("Leche", UnidadMedida.LITRO);

    private final GestorAsignacion gestor = new GestorAsignacion(
            new AsignacionPosibleRepositoryEnMemoria(), new AsignacionRepositoryEnMemoria(),
            mock(GestorDonaciones.class), mock(AvisadorAsignacion.class));
    private final Necesidad necesidad = necesidad(1);
    private final Necesidad otraNecesidad = necesidad(2);

    private Necesidad necesidad(long id) {
        return new NecesidadExtraordinaria(new UUID(0, id), LECHE, "desc", 100f, "situacion", mock(GestorAsignacion.class));
    }

    private void asignar(Necesidad paraNecesidad, LocalDateTime fecha, float cantidad) {
        Asignacion asignacion = mock(Asignacion.class);
        DonacionIndependiente donacion = mock(DonacionIndependiente.class);
        when(asignacion.getNecesidad()).thenReturn(paraNecesidad);
        when(asignacion.getFecha()).thenReturn(fecha);
        when(asignacion.getDonacion()).thenReturn(donacion);
        when(donacion.cantidadTotal()).thenReturn(cantidad);
        gestor.guardarRealizada(asignacion);
    }

    @Test
    void sinAsignacionesLoCubiertoEsCero() {
        assertEquals(0f, gestor.cantidadAsignada(necesidad, null, null));
    }

    @Test
    void sumaLasDonacionesAsignadasASaNecesidadSinAcotar() {
        asignar(necesidad, LocalDateTime.of(2026, 9, 10, 9, 0), 10f);
        asignar(necesidad, LocalDateTime.of(2026, 10, 20, 9, 0), 5f);

        assertEquals(15f, gestor.cantidadAsignada(necesidad, null, null));
    }

    @Test
    void ignoraLasAsignacionesDeOtrasNecesidades() {
        asignar(necesidad, LocalDateTime.of(2026, 9, 10, 9, 0), 10f);
        asignar(otraNecesidad, LocalDateTime.of(2026, 9, 10, 9, 0), 99f);

        assertEquals(10f, gestor.cantidadAsignada(necesidad, null, null));
    }

    @Test
    void elRangoDeFechasEsInclusivoYCompararPorDia() {
        LocalDate desde = LocalDate.of(2026, 9, 1);
        LocalDate hasta = LocalDate.of(2026, 9, 30);
        asignar(necesidad, LocalDateTime.of(2026, 8, 31, 23, 59), 1f);
        asignar(necesidad, LocalDateTime.of(2026, 9, 1, 0, 0), 10f);
        asignar(necesidad, LocalDateTime.of(2026, 9, 30, 23, 59), 20f);
        asignar(necesidad, LocalDateTime.of(2026, 10, 1, 0, 0), 100f);

        assertEquals(30f, gestor.cantidadAsignada(necesidad, desde, hasta));
    }

    @Test
    void losExtremosNulosNoAcotan() {
        asignar(necesidad, LocalDateTime.of(2026, 9, 10, 9, 0), 10f);
        asignar(necesidad, LocalDateTime.of(2026, 11, 10, 9, 0), 20f);

        assertEquals(10f, gestor.cantidadAsignada(necesidad, null, LocalDate.of(2026, 9, 30)));
        assertEquals(20f, gestor.cantidadAsignada(necesidad, LocalDate.of(2026, 10, 1), null));
    }
}
