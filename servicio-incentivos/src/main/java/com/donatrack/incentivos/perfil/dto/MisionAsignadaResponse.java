package com.donatrack.incentivos.perfil.dto;

import java.time.LocalDate;

public record MisionAsignadaResponse(
    String descripcion,
    String insignia,
    LocalDate fechaCompletada
) {
}

