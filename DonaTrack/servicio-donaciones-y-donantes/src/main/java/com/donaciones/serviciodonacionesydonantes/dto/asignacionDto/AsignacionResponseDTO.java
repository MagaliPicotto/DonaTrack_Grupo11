package com.donaciones.serviciodonacionesydonantes.dto.asignacionDto;

import java.time.LocalDateTime;

public record AsignacionResponseDTO(
    String descripcionDonacion,
    String entidadAsignada,
    LocalDateTime fecha
) {}