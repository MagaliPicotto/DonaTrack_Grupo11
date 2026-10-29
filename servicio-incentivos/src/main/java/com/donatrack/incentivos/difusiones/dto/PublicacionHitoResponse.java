package com.donatrack.incentivos.difusiones.dto;

import java.util.UUID;

public record PublicacionHitoResponse(
    int numero,
    UUID idPersona,
    String mision,
    String insignia,
    String redSocial,
    String textoPromptImagen,
    String descripcionPublicacion,
    String imagenGeneradaUrl,
    String urlPublicacion,
    String estado,
    String fechaCreacion,
    String fechaPublicacion,
    String mensajeError
) {
}
