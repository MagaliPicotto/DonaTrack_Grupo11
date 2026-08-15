package com.logistica.servicio_logistica.camion.dto;

import com.logistica.servicio_logistica.camion.models.Camion;


public record CamionDto(
    String patente,
    int volumen,
    int altura,
    int carga,
    boolean disponible
) {
    public CamionDto(Camion camion) {
        this(
            camion.getPatente(),
            camion.getVolumen(),
            camion.getAltura(),
            camion.getCarga(),
            camion.estaDisponible()
        );
    }
}
