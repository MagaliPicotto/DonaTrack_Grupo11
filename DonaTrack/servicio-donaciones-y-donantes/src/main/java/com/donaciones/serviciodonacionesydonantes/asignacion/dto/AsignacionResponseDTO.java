package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.time.LocalDateTime;

public record AsignacionResponseDTO(
    String descripcionDonacion,
    String entidadAsignada,
    LocalDateTime fecha
) {}