package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.time.LocalDate;

public record SegmentoDisponibleResponse(
    Integer idNecesidad,
    Integer idDonante,
    String descripcionDonacion,
    String subcategoria,
    Float cantidadTotal,
    String estado,
    LocalDate fechaAsignacion,
    LocalDate fechaVencimiento
) {
}
