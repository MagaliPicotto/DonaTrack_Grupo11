package com.donatrack.cliente.web;

import java.util.List;
import java.util.UUID;

/** Respuesta de GET /personas/actual de servicio-donaciones. */
public record PersonaActual(
        UUID idPersona,
        String tipoPersona,
        List<String> roles,
        UUID idDonante,
        UUID idEntidad,
        boolean registroCompleto) {
}
