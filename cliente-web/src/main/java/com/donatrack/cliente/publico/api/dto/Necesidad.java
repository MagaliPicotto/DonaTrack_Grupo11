package com.donatrack.cliente.publico.api.dto;

import java.util.UUID;

/**
 * NecesidadResponse (donaciones: GET /entidades/{id}/necesidades).
 * {@code tipo}: RECURRENTE | EXTRAORDINARIA. {@code situacion} solo viene en extraordinarias
 * y {@code tipoPeriodo} solo en recurrentes.
 */
public record Necesidad(UUID id, String tipo, String subcategoria, String unidadMedida, String descripcion,
                        float cantidadSolicitada, float cantidadCubierta, boolean satisfecha,
                        String situacion, String tipoPeriodo) {
}
