package com.logistica.servicio_logistica.entrega.dto;

import java.util.List;
import java.util.UUID;

import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Entrega;

public record EntregaGeneradaDto(
    String idEntrega,       // ← cambio: int → String
    Integer cuadrante,
    List<UUID> idsDonaciones
) {
    public EntregaGeneradaDto(Entrega entrega) {
        this(
            entrega.getId(),               // ya devuelve String, encaja directo
            entrega.getCuadrante(),
            entrega.getCarga().stream()
                .map(DonacionAsignada::getId)
                .toList()
        );
    }
}
