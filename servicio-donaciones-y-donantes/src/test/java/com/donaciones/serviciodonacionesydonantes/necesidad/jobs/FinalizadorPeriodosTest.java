package com.donaciones.serviciodonacionesydonantes.necesidad.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;

class FinalizadorPeriodosTest {
    private static final Subcategoria LECHE = new Subcategoria("Leche", UnidadMedida.LITRO);

    private final GestorAsignacion gestorAsignacion = mock(GestorAsignacion.class);
    private final GestorNecesidades gestorNecesidades = mock(GestorNecesidades.class);

    private NecesidadRecurrente semanal(long id, LocalDate inicio) {
        return new NecesidadRecurrente(new UUID(0, id), LECHE, "desc", TipoPeriodo.SEMANAL, inicio, 50f, gestorAsignacion);
    }

    @Test
    void cierraLosPeriodosVencidosYNoTocaVigentesNiDesactivadasNiExtraordinarias() {
        LocalDate hoy = LocalDate.now();
        NecesidadRecurrente vencida = semanal(1, hoy.minusWeeks(3));
        NecesidadRecurrente vigente = semanal(2, hoy);
        NecesidadRecurrente desactivada = semanal(3, hoy.minusWeeks(3));
        desactivada.desactivar();
        NecesidadExtraordinaria extraordinaria =
            new NecesidadExtraordinaria(new UUID(0, 4), LECHE, "desc", 30f, "situacion", gestorAsignacion);
        when(gestorNecesidades.getNecesidades())
            .thenReturn(List.<Necesidad>of(vencida, vigente, desactivada, extraordinaria));

        new FinalizadorPeriodos(gestorNecesidades).finalizarPeriodosCumplidos();

        assertEquals(1, vencida.getHistorialPeriodos().size());
        assertTrue(vencida.getPeriodoActual().contiene(hoy));
        assertTrue(vigente.getHistorialPeriodos().isEmpty());
        assertTrue(desactivada.getHistorialPeriodos().isEmpty());
        assertEquals(hoy.minusWeeks(3), desactivada.getPeriodoActual().getInicioPeriodo());
    }
}
