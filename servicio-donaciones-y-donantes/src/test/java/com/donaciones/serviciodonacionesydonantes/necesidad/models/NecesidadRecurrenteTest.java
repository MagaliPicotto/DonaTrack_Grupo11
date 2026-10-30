package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

class NecesidadRecurrenteTest {
    private static final UUID ID = new UUID(0, 1);
    private static final Subcategoria LECHE = new Subcategoria("Leche", UnidadMedida.LITRO);
    private static final LocalDate INICIO = LocalDate.of(2026, 9, 1);

    private final GestorAsignacion gestorAsignacion = mock(GestorAsignacion.class);

    private NecesidadRecurrente mensualDesdeSeptiembre() {
        return new NecesidadRecurrente(ID, LECHE, "Leche para el comedor", TipoPeriodo.MENSUAL, INICIO, 50f, gestorAsignacion);
    }

    private static LocalDate fecha(int mes, int dia) {
        return LocalDate.of(2026, mes, dia);
    }

    // --- Períodos

    @Test
    void elPrimerPeriodoTerminaElUltimoDiaDelPeriodo() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();

        assertEquals(INICIO, necesidad.getPeriodoActual().getInicioPeriodo());
        assertEquals(fecha(9, 30), necesidad.getPeriodoActual().getFinPeriodo());
    }

    @Test
    void verificarFinPeriodo_elUltimoDiaDelPeriodoTodaviaEsElMismoPeriodo() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();

        necesidad.verificarFinPeriodo(fecha(9, 30));

        assertTrue(necesidad.getHistorialPeriodos().isEmpty());
        assertEquals(INICIO, necesidad.getPeriodoActual().getInicioPeriodo());
    }

    @Test
    void verificarFinPeriodo_alVencerArchivaElPeriodoYArrancaElSiguienteSinHuecos() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();

        necesidad.verificarFinPeriodo(fecha(10, 1));

        assertEquals(1, necesidad.getHistorialPeriodos().size());
        assertEquals(INICIO, necesidad.getHistorialPeriodos().get(0).getInicioPeriodo());
        assertEquals(fecha(10, 1), necesidad.getPeriodoActual().getInicioPeriodo());
        assertEquals(fecha(10, 31), necesidad.getPeriodoActual().getFinPeriodo());
    }

    @Test
    void verificarFinPeriodo_conVariosPeriodosVencidosSaltaAlPeriodoDelCicloQueContieneHoy() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();

        necesidad.verificarFinPeriodo(fecha(11, 15));

        // Solo se archiva el período vencido; los intermedios (octubre) no se guardan.
        assertEquals(1, necesidad.getHistorialPeriodos().size());
        assertEquals(INICIO, necesidad.getHistorialPeriodos().get(0).getInicioPeriodo());
        assertEquals(fecha(11, 1), necesidad.getPeriodoActual().getInicioPeriodo());
        assertEquals(fecha(11, 30), necesidad.getPeriodoActual().getFinPeriodo());
    }

    @Test
    void elPeriodoNuevoReplicaLaCantidadDelUltimoPeriodo() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        necesidad.setCantidadSolicitada(80f);

        necesidad.verificarFinPeriodo(fecha(10, 1));

        assertEquals(80f, necesidad.getPeriodoActual().getCantidadSolicitada());
    }

    @Test
    void setCantidadSolicitada_modificaSoloElPeriodoActual() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        necesidad.verificarFinPeriodo(fecha(10, 1));

        necesidad.setCantidadSolicitada(80f);

        assertEquals(80f, necesidad.getCantidadSolicitada());
        assertEquals(50f, necesidad.getHistorialPeriodos().get(0).getCantidadSolicitada());
    }

    @Test
    void cambiarTipoPeriodo_recalculaElFinDelPeriodoActualManteniendoElInicio() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();

        necesidad.cambiarTipoPeriodo(TipoPeriodo.SEMANAL);

        assertEquals(TipoPeriodo.SEMANAL, necesidad.getTipoPeriodo());
        assertEquals(INICIO, necesidad.getPeriodoActual().getInicioPeriodo());
        assertEquals(fecha(9, 7), necesidad.getPeriodoActual().getFinPeriodo());
    }

    @Test
    void cambiarTipoPeriodo_elPeriodoSiguienteUsaElTipoNuevo() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        necesidad.cambiarTipoPeriodo(TipoPeriodo.SEMANAL);

        necesidad.verificarFinPeriodo(fecha(9, 8));

        assertEquals(fecha(9, 8), necesidad.getPeriodoActual().getInicioPeriodo());
        assertEquals(fecha(9, 14), necesidad.getPeriodoActual().getFinPeriodo());
    }

    @Test
    void cambiarTipoPeriodo_nuloEsInvalido() {
        assertThrows(SolicitudInvalidaException.class, () -> mensualDesdeSeptiembre().cambiarTipoPeriodo(null));
    }

    // --- Elegibilidad, desactivar y reactivar

    @Test
    void esElegible_soloDentroDelPeriodoVigente() {
        NecesidadRecurrente necesidad = new NecesidadRecurrente(
            ID, LECHE, "desc", TipoPeriodo.MENSUAL, fecha(11, 1), 50f, gestorAsignacion);

        assertFalse(necesidad.esElegible(fecha(10, 28)));
        assertTrue(necesidad.esElegible(fecha(11, 1)));
    }

    @Test
    void esElegible_unaNecesidadDesactivadaNoRecibeDonaciones() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        necesidad.desactivar();

        assertFalse(necesidad.esElegible(fecha(9, 15)));
    }

    @Test
    void esElegible_conElPeriodoVencidoLoActualizaYEsElegible() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();

        assertTrue(necesidad.esElegible(fecha(10, 5)));
        assertEquals(fecha(10, 1), necesidad.getPeriodoActual().getInicioPeriodo());
    }

    @Test
    void desactivar_noCierraElPeriodoActualNiCreaPeriodosNuevos() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        necesidad.desactivar();

        necesidad.verificarFinPeriodo(fecha(12, 20));

        assertFalse(necesidad.isActiva());
        assertTrue(necesidad.getHistorialPeriodos().isEmpty());
        assertEquals(INICIO, necesidad.getPeriodoActual().getInicioPeriodo());
    }

    @Test
    void reactivar_conElPeriodoTodaviaVigenteLoRetoma() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        necesidad.desactivar();

        necesidad.reactivar(fecha(9, 15));

        assertTrue(necesidad.isActiva());
        assertTrue(necesidad.getHistorialPeriodos().isEmpty());
        assertEquals(INICIO, necesidad.getPeriodoActual().getInicioPeriodo());
    }

    @Test
    void reactivar_conElPeriodoVencidoLoArchivaYSaltaAlPeriodoDeHoy() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        necesidad.desactivar();

        necesidad.reactivar(fecha(11, 15));

        assertTrue(necesidad.isActiva());
        assertEquals(1, necesidad.getHistorialPeriodos().size());
        assertEquals(fecha(11, 1), necesidad.getPeriodoActual().getInicioPeriodo());
    }

    // --- Cobertura

    @Test
    void cantidadCubierta_consultaLasAsignacionesDelPeriodoActualPorFecha() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        when(gestorAsignacion.cantidadAsignada(same(necesidad), eq(INICIO), eq(fecha(9, 30)))).thenReturn(20f);

        assertEquals(20f, necesidad.cantidadCubierta());
        assertFalse(necesidad.estaSatisfecha());
    }

    @Test
    void estaSatisfecha_cuandoLoCubiertoAlcanzaLoSolicitado() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        when(gestorAsignacion.cantidadAsignada(same(necesidad), any(), any())).thenReturn(50f);

        assertTrue(necesidad.estaSatisfecha());
    }

    @Test
    void bajarLaCantidadPorDebajoDeLoCubierto_quedaSatisfecha() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        when(gestorAsignacion.cantidadAsignada(same(necesidad), any(), any())).thenReturn(30f);
        assertFalse(necesidad.estaSatisfecha());

        necesidad.setCantidadSolicitada(20f);

        assertTrue(necesidad.estaSatisfecha());
    }

    @Test
    void estaSatisfechaPeriodo_evaluaUnPeriodoDelHistorial() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        when(gestorAsignacion.cantidadAsignada(same(necesidad), eq(INICIO), eq(fecha(9, 30)))).thenReturn(50f);
        necesidad.verificarFinPeriodo(fecha(10, 1));

        assertTrue(necesidad.estaSatisfechaPeriodo(necesidad.getHistorialPeriodos().get(0)));
        assertFalse(necesidad.estaSatisfecha());
    }

    @Test
    void alCerrarUnPeriodoQuedaGuardadoLoQueLlegoACubrir() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        when(gestorAsignacion.cantidadAsignada(same(necesidad), eq(INICIO), eq(fecha(9, 30)))).thenReturn(35f);

        necesidad.verificarFinPeriodo(fecha(10, 1));

        assertEquals(35f, necesidad.getHistorialPeriodos().get(0).cantidadCubiertaRegistrada());
    }

    @Test
    void sincronizarCobertura_guardaLoCubiertoDelPeriodoActual() {
        NecesidadRecurrente necesidad = mensualDesdeSeptiembre();
        when(gestorAsignacion.cantidadAsignada(same(necesidad), eq(INICIO), eq(fecha(9, 30)))).thenReturn(20f);
        assertEquals(0f, necesidad.getPeriodoActual().cantidadCubiertaRegistrada());

        necesidad.sincronizarCobertura();

        assertEquals(20f, necesidad.getPeriodoActual().cantidadCubiertaRegistrada());
    }

    // --- Validaciones

    @Test
    void laCantidadDebeSerEnteraParaLaUnidadUNIDAD() {
        Subcategoria pan = new Subcategoria("Pan", UnidadMedida.UNIDAD);

        assertThrows(SolicitudInvalidaException.class, () -> new NecesidadRecurrente(
            ID, pan, "desc", TipoPeriodo.MENSUAL, INICIO, 2.5f, gestorAsignacion));
    }

    @Test
    void elTipoDePeriodoYElInicioSonObligatorios() {
        assertThrows(SolicitudInvalidaException.class, () -> new NecesidadRecurrente(
            ID, LECHE, "desc", null, INICIO, 50f, gestorAsignacion));
        assertThrows(SolicitudInvalidaException.class, () -> new NecesidadRecurrente(
            ID, LECHE, "desc", TipoPeriodo.MENSUAL, null, 50f, gestorAsignacion));
    }
}
