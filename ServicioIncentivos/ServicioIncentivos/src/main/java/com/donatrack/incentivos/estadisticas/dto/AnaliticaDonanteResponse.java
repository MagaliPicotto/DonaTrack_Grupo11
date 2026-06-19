package com.donatrack.incentivos.estadisticas.dto;

public record AnaliticaDonanteResponse(
    int totalDonaciones,
    int totalBienesDonados,
    int organizacionesAyudadas,
    Integer posicionRanking
) {
}
