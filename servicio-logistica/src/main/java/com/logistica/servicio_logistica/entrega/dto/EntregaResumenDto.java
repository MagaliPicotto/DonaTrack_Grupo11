package com.logistica.servicio_logistica.entrega.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;

public record EntregaResumenDto(
    String idEntrega,
    Estado estadoActual,
    LocalDate fechaEntrega,
    Direccion direccionEntrega,
    List<UUID> idsDonaciones,
    List<String> fotos,
    String patenteCamion
) {
    public EntregaResumenDto(Entrega entrega) {
        this(
            entrega.getId(),
            entrega.getEstadoActual(),
            entrega.getFechaEntrega(),
            entrega.getDireccionEntrega(),
            entrega.getCarga().stream().map(DonacionAsignada::getId).toList(),
            entrega.getFotos(),
            entrega.getPatenteCamion()
        );
    }
}
