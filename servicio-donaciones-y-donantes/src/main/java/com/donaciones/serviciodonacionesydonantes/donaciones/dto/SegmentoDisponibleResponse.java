package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.UUID;
import java.time.LocalDate;

public record SegmentoDisponibleResponse(
    UUID idNecesidad,
    UUID idDonante,
    String descripcionDonacion,
    String subcategoria,
    Float cantidadTotal,
    String estado,
    LocalDate fechaAsignacion,
    LocalDate fechaVencimiento
) {
}
