package com.donatrack.incentivos.difusiones.client.dto;

public record EnviarHitoRequest(
    int numeroPublicacion,
    String redSocial,
    String textoPromptImagen,
    String descripcionPublicacion
) {
}
