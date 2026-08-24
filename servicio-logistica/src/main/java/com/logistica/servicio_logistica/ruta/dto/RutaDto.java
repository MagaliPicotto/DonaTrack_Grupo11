package com.logistica.servicio_logistica.ruta.dto;

import java.time.LocalDate;
import java.util.List;

import com.logistica.servicio_logistica.ruta.models.Ruta;

public record RutaDto(
    String patenteCamion,
    LocalDate fecha,
    List<String> idEntregas
) {
    public RutaDto(Ruta ruta) {
        this(
            ruta.getCamion().getPatente(),
            ruta.getFecha(),
            ruta.getEntregas().stream()
                .map(e -> String.valueOf(e.getId()))
                .toList()
        );
    }
}