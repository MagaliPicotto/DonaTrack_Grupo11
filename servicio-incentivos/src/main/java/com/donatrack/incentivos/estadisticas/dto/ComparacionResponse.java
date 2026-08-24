package com.donatrack.incentivos.estadisticas.dto;

public record ComparacionResponse(
    int donacionesMesBase,
    int donacionesMesComparacion,
    int bienesMesBase,
    int bienesMesComparacion,
    int organizacionesAyudadasMesBase,
    int organizacionesAyudadasMesComparacion
) {
}
