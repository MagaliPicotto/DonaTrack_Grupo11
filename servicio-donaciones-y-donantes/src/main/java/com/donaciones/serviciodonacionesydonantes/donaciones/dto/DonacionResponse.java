package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.UUID;
import java.time.LocalDate;
import java.util.List;

/**
 * Donación independiente para la API.
 * estado: valor de TipoEstadoDonacion (EN_DEPOSITO, ASIGNADO, ...).
 * fecha: registro de la donación; fechaAsignacion: null si todavía no se asignó.
 * Los datos de la entidad vienen null si no hay asignación.
 */
public record DonacionResponse(
    UUID idDonacion,
    UUID idDonante,
    String descripcionDonacion,
    String categoria,
    String subcategoria,
    Float cantidadTotal,
    String estado,
    LocalDate fecha,
    LocalDate fechaAsignacion,
    LocalDate fechaVencimiento,
    UUID idEntidad,
    String razonSocialEntidad,
    String organizacionCuit,
    List<BienResponse> bienes
) {
}
