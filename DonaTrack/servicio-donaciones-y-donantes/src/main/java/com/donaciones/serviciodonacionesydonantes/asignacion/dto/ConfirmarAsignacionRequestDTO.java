package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

public record ConfirmarAsignacionRequestDTO(
    String documentoDonante,      // para encontrar al donante
    String descripcionDonacion,   // para encontrar la donación (único identificador disponible)
    String razonSocialEntidad     // entidad beneficiaria elegida por el admin
) {}