package com.logistica.servicio_logistica.entrega.dto;

import java.util.List;

import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Entrega;

public record EntregaGeneradaDto(
    int idEntrega,
    Integer cuadrante,
    List<Integer> idsDonaciones
) {
    public EntregaGeneradaDto(Entrega entrega) {
        this(
            entrega.getId(),
            entrega.getCuadrante(),
            entrega.getCarga().stream()
                .map(DonacionAsignada::getId)
                .toList()
        );
    }
}
