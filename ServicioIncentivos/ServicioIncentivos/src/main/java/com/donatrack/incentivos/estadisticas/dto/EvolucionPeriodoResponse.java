package com.donatrack.incentivos.estadisticas.dto;

public record EvolucionPeriodoResponse(
    String periodo,
    int cantidadDonaciones,
    int cantidadBienesDonados,
    int organizacionesAyudadas
) {
}
