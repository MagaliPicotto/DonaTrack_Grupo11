package com.donatrack.incentivos.perfil.dto;

import java.time.LocalDate;

public record MisionCompletadaResponse(
    String descripcion,
    String insignia,
    LocalDate fechaCompletada
) {
}
