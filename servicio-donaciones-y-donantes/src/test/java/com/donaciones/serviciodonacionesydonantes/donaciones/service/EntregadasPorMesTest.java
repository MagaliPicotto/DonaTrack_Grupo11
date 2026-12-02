package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.AvisadorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

/** Entregadas por mes para el panel: una consulta agrupada y los meses sin entregas en 0. */
class EntregadasPorMesTest {

    private final DonacionIndependienteRepository repositorio = mock(DonacionIndependienteRepository.class);
    private final GestorDonaciones gestor = new GestorDonaciones(mock(ClienteServicioIncentivos.class),
        mock(DonacionRepository.class), repositorio, mock(NotificacionClient.class), mock(AvisadorAsignacion.class));

    @Test
    void completaLosMesesSinEntregasConCeroYRespetaElOrden() {
        YearMonth julio = YearMonth.of(2026, 7);
        YearMonth diciembre = YearMonth.of(2026, 12);
        when(repositorio.contarEntregadasPorMes(julio, diciembre)).thenReturn(Map.of(
            YearMonth.of(2026, 9), 4L, YearMonth.of(2026, 11), 7L));

        Map<YearMonth, Long> porMes = gestor.entregadasPorMes(julio, diciembre);

        assertEquals(List.of(julio, YearMonth.of(2026, 8), YearMonth.of(2026, 9), YearMonth.of(2026, 10),
            YearMonth.of(2026, 11), diciembre), List.copyOf(porMes.keySet()));
        assertEquals(List.of(0L, 0L, 4L, 0L, 7L, 0L), List.copyOf(porMes.values()));
        verify(repositorio, times(1)).contarEntregadasPorMes(julio, diciembre);
    }

    @Test
    void rangoInvalido_400() {
        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.entregadasPorMes(YearMonth.of(2026, 12), YearMonth.of(2026, 7)));
        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.entregadasPorMes(YearMonth.of(2023, 1), YearMonth.of(2026, 1)));
        assertThrows(SolicitudInvalidaException.class, () -> gestor.entregadasPorMes(null, YearMonth.of(2026, 1)));
    }
}
