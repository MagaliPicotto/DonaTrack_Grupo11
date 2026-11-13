package com.donatrack.cliente.publico.api.dto;

/** Subconjunto de EstadisticasSistemaResponse (incentivos: GET /estadisticas/sistema). */
public record EstadisticasSistema(Totales totales) {

    public record Totales(int donaciones, int bienesDonados, int organizacionesAyudadas, int donantesActivos) {
    }

}
