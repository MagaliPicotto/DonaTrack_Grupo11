package com.donaciones.serviciodonacionesydonantes.necesidad.jobs;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;

class FinalizadorPeriodosTest {
    private final GestorNecesidades gestorNecesidades = mock(GestorNecesidades.class);

    // El cierre de períodos (y qué se guarda) se prueba en GestorNecesidadesTest.
    @Test
    void delegaEnElGestorElCierreDeLosPeriodosVencidos() {
        new FinalizadorPeriodos(gestorNecesidades).finalizarPeriodosCumplidos();

        verify(gestorNecesidades).finalizarPeriodosVencidos();
    }
}
