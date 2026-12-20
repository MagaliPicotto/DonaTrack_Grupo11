package com.logistica.servicio_logistica.entrega.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;

/**
 * camionLlego: en traslado, si el camión ya llegó a la parada (el chofer pasó a ella con «siguiente» o terminó el
 * recorrido): recién ahí la entidad puede confirmar la recepción o informar que no la recibió. null fuera de traslado
 * o si no se calculó.
 * recorrido: cómo va la ruta respecto de esta parada (SIN_INICIAR, EN_CAMINO, LLEGO o FINALIZADO); null si la entrega
 * no está en una ruta. idChofer: quien sigue la ruta (null si no se inició). direccionEntrega: la de la entidad.
 */
public record SeguimientoDto(
    UUID idDonacion,
    String idEntrega,
    Estado estado,
    String patenteCamion,
    LocalDate fechaEntrega,
    Boolean camionLlego,
    String recorrido,
    String idChofer,
    Direccion direccionEntrega
) {
    public SeguimientoDto(UUID idDonacion, Entrega entrega) {
        this(
            idDonacion,
            entrega.getId(),
            entrega.getEstadoActual(),
            entrega.getPatenteCamion(),
            entrega.getFechaEntrega(),
            null,
            null,
            null,
            entrega.getDireccionEntrega()
        );
    }
}
