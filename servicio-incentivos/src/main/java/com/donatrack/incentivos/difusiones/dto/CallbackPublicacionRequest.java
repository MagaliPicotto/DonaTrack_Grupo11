package com.donatrack.incentivos.difusiones.dto;

import java.util.UUID;

import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;

public record CallbackPublicacionRequest(
    // Se llama "numero" por compatibilidad con el workflow de n8n; es el id (UUID) de la publicación.
    UUID numeroPublicacion,
    String urlPublicacion,
    EstadoPublicacionHito estado,
    String mensajeError
) {
}


