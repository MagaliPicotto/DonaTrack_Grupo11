package com.logistica.servicio_logistica.camion.dto;

import com.logistica.servicio_logistica.camion.models.Camion;


public record CamionDto(
    String patente,
    float volumen,
    float altura,
    float peso,
    boolean disponible
) {
    public CamionDto(Camion camion) {
        this(
            camion.getPatente(),
            camion.getVolumen(),
            camion.getAltura(),
            camion.getPeso(),
            camion.estaDisponible()
        );
    }
}
