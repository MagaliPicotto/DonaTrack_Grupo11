package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.UUID;
import java.time.LocalDate;
import java.util.List;

public record DonacionResponse(
    UUID idDonacion,
    UUID idDonante,
    String descripcionDonacion,
    String subcategoria,
    Float cantidadTotal,
    String estado,
    LocalDate fechaAsignacion,
    LocalDate fechaVencimiento,
    String organizacionCuit,
    List<BienResponse> bienes
) {
}
