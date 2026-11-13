package com.donatrack.cliente.publico.api.dto;

import java.util.UUID;

/**
 * Solo front. PENDIENTE de backend: EntidadResponse todavía no trae coordenadas.
 * {@code ultimaEntrega} viene como texto ISO (yyyy-MM-dd) para que el JSON del mapa sea simple.
 */
public record PuntoMapa(UUID idEntidad, String razonSocial, String tipoJuridico, String rubro, String ciudad,
                        double latitud, double longitud, long donacionesRecibidas, String ultimaEntrega) {
}
