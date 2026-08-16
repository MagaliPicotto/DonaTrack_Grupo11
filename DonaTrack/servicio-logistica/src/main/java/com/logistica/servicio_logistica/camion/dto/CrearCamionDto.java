package com.logistica.servicio_logistica.camion.dto;


public record CrearCamionDto(
    String patente,
    int volumen,
    int altura,
    int carga,
    boolean disponible
) {}
