package com.donatrack.incentivos.donaciones.client.dto;

import java.util.UUID;

/** Parte de {@code GET /personas/actual} que este servicio necesita para autorizar. */
public record PersonaActualResponse(UUID idDonante) {
}
