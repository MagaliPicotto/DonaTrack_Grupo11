package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.time.LocalDate;
import java.util.List;

public record DonacionResponse(
    Integer idDonacion,
    Integer idDonante,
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
