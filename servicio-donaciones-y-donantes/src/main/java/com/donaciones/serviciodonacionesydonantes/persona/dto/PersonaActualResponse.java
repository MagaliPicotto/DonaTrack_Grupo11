package com.donaciones.serviciodonacionesydonantes.persona.dto;

import java.util.List;
import java.util.UUID;

/**
 * Quién es el usuario logueado dentro de DonaTrack. Lo usan el frontend y los otros servicios para
 * saber a qué persona, donante o entidad corresponde el token, sin un endpoint por cada rol.
 */
public record PersonaActualResponse(
        UUID idPersona,
        String tipoPersona,
        List<String> roles,
        UUID idDonante,
        UUID idEntidad,
        boolean registroCompleto) {
}
