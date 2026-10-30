package com.donatrack.incentivos.difusiones.client.dto;

import java.util.UUID;

public record EnviarHitoRequest(
    UUID numeroPublicacion,
    String redSocial,
    String textoPromptImagen,
    String descripcionPublicacion
) {
}
