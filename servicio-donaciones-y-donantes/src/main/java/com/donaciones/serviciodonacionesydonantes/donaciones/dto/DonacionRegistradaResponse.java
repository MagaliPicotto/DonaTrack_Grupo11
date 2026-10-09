package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.List;

public record DonacionRegistradaResponse(
    Integer id,
    Integer idDonante,
    String descripcion,
    List<BienResponse> bienes,
    List<DonacionResponse> donacionesIndependientes
) {
}
