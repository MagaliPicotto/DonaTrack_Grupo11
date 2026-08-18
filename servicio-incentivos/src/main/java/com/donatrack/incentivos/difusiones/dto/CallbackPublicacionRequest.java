package com.donatrack.incentivos.difusiones.dto;

import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;

public record CallbackPublicacionRequest(
    int numeroPublicacion,
    String urlPublicacion,
    EstadoPublicacionHito estado,
    String mensajeError
) {
}


