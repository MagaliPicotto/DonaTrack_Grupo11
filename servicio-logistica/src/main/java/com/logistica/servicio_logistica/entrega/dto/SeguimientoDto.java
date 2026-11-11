package com.logistica.servicio_logistica.entrega.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;

public record SeguimientoDto(
    UUID idDonacion,
    String idEntrega,
    Estado estado,
    String patenteCamion,
    LocalDate fechaEntrega
) {
    public SeguimientoDto(UUID idDonacion, Entrega entrega) {
        this(
            idDonacion,
            entrega.getId(),
            entrega.getEstadoActual(),
            entrega.getPatenteCamion(),
            entrega.getFechaEntrega()
        );
    }
}
