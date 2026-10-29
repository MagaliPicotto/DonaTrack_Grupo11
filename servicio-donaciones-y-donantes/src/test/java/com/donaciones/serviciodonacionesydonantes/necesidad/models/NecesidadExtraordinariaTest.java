package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;

class NecesidadExtraordinariaTest {
    private static final UUID ID = new UUID(0, 2);
    private static final Subcategoria ROPA = new Subcategoria("Ropa", UnidadMedida.UNIDAD);

    private final GestorAsignacion gestorAsignacion = mock(GestorAsignacion.class);

    private NecesidadExtraordinaria abrigos() {
        return new NecesidadExtraordinaria(ID, ROPA, "Abrigos por ola de frío", 30f, "Emergencia climática", gestorAsignacion);
    }

    @Test
    void guardaLaUnidadDeLaSubcategoria() {
        assertEquals(UnidadMedida.UNIDAD, abrigos().getUnidad());
    }

    @Test
    void cantidadCubierta_sumaTodasLasAsignacionesSinAcotarPorFecha() {
        NecesidadExtraordinaria necesidad = abrigos();
        when(gestorAsignacion.cantidadAsignada(same(necesidad), isNull(), isNull())).thenReturn(10f);

        assertEquals(10f, necesidad.cantidadCubierta());
        assertFalse(necesidad.estaSatisfecha());
    }

    @Test
    void estaSatisfecha_cuandoLoCubiertoAlcanzaOSuperaLoSolicitado() {
        NecesidadExtraordinaria necesidad = abrigos();
        when(gestorAsignacion.cantidadAsignada(same(necesidad), isNull(), isNull())).thenReturn(35f);

        assertTrue(necesidad.estaSatisfecha());
    }

    @Test
    void esElegible_soloMientrasEstaActiva() {
        NecesidadExtraordinaria necesidad = abrigos();
        LocalDate hoy = LocalDate.of(2026, 10, 28);
        assertTrue(necesidad.esElegible(hoy));

        necesidad.desactivar();
        assertFalse(necesidad.esElegible(hoy));

        necesidad.reactivar();
        assertTrue(necesidad.esElegible(hoy));
    }

    @Test
    void setCantidadSolicitada_validaLaUnidad() {
        NecesidadExtraordinaria necesidad = abrigos();

        assertThrows(SolicitudInvalidaException.class, () -> necesidad.setCantidadSolicitada(2.5f));
        necesidad.setCantidadSolicitada(40f);

        assertEquals(40f, necesidad.getCantidadSolicitada());
    }

    @Test
    void laCantidadInicialDebeSerValida() {
        assertThrows(SolicitudInvalidaException.class, () ->
            new NecesidadExtraordinaria(ID, ROPA, "desc", 0f, "situacion", gestorAsignacion));
    }

    @Test
    void laSituacionSeConserva() {
        assertEquals("Emergencia climática", abrigos().getSituacion());
    }
}
