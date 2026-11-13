package com.donatrack.cliente.publico.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Subconjunto de DonacionResponse (donaciones: GET /donaciones-independientes?estado=ENTREGADO).
 * {@code unidad} (del bien) y {@code fechaEntrega} son campos solo del front.
 */
public record DonacionEntregada(UUID idDonacion, String descripcionDonacion, String categoria, String subcategoria,
                                Float cantidadTotal, String unidad, LocalDate fechaEntrega,
                                UUID idEntidad, String razonSocialEntidad, String fotoRecepcion) {
}
