package com.logistica.servicio_logistica.ruta.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;

/**
 * Ruta de un camión para una fecha, armada para el mapa del administrador: ubicación del camión (última entrega cerrada
 * o el depósito) y las paradas en el orden de la ruta, cada una con su dirección (y coordenadas), estado y donaciones.
 */
public record RutaDelDiaDto(
    String patenteCamion,
    LocalDate fecha,
    double latitudCamion,
    double longitudCamion,
    List<Parada> paradas,
    String idChofer,
    java.time.LocalDateTime fechaInicio
) {

    /** estado: estado actual de la entrega (PENDIENTE, EN_TRASLADO, ENTREGADA, NO_RECIBIDA...); null si no existe. */
    public record Parada(
        int orden,
        String idEntrega,
        Direccion direccionEntrega,
        String estado,
        List<UUID> idsDonaciones
    ) {
    }
}
