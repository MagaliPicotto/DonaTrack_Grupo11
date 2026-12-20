package com.logistica.servicio_logistica.entrega.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;

/**
 * camionLlego: en traslado, si el camión ya llegó a la parada (el chofer pasó a ella con «siguiente» o terminó el
 * recorrido): recién ahí la entidad puede confirmar la recepción o informar que no la recibió. null fuera de traslado
 * o si no se calculó.
 */
public record SeguimientoDto(
    UUID idDonacion,
    String idEntrega,
    Estado estado,
    String patenteCamion,
    LocalDate fechaEntrega,
    Boolean camionLlego
) {
    public SeguimientoDto(UUID idDonacion, Entrega entrega) {
        this(
            idDonacion,
            entrega.getId(),
            entrega.getEstadoActual(),
            entrega.getPatenteCamion(),
            entrega.getFechaEntrega(),
            null
        );
    }
}
