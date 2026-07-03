package com.donatrack.incentivos.difusiones.dto;

public record PublicacionHitoResponse(
    int numero,
    String tipoDocumento,
    String documento,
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
