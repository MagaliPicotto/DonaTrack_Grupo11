package com.donatrack.incentivos.estadisticas.dto;

import java.util.List;

/**
 * Información agregada del sistema para las personas administradoras: totales del rango y evolución por período.
 */
public record EstadisticasSistemaResponse(
    Totales totales,
    List<PeriodoSistema> evolucion
) {

    public record Totales(
        int donaciones,
        int bienesDonados,
        int organizacionesAyudadas,
        int donantesActivos
    ) {
    }

    public record PeriodoSistema(
        String periodo,
        int cantidadDonaciones,
        int cantidadBienesDonados,
        int organizacionesAyudadas,
        int donantesActivos
    ) {
    }
}
