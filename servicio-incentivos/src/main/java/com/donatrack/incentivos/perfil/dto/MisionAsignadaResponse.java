package com.donatrack.incentivos.perfil.dto;

import java.time.LocalDateTime;

public record MisionAsignadaResponse(
    String descripcion,
    String insignia,
    LocalDateTime fechaCompletada
) {
}

