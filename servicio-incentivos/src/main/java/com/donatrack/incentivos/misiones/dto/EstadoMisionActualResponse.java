package com.donatrack.incentivos.misiones.dto;

public record EstadoMisionActualResponse(
    String descripcionMision,
    String descripcionInsignia,
    int objetivo,
    int progresoActual,
    boolean completada
) {
}
