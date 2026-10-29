package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.UUID;
import java.util.List;

public record DonacionRegistradaResponse(
    UUID id,
    UUID idDonante,
    String descripcion,
    List<BienResponse> bienes,
    List<DonacionResponse> donacionesIndependientes
) {
}
