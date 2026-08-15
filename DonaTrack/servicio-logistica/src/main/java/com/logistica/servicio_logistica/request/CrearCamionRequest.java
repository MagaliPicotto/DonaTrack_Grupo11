package com.logistica.servicio_logistica.request;


public record CrearCamionRequest(
    String patente,
    int volumen,
    int altura,
    int carga,
    boolean disponible
) {}
