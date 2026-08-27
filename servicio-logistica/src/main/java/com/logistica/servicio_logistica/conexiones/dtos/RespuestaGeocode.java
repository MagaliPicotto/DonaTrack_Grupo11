package com.logistica.servicio_logistica.conexiones.dtos;

public record RespuestaGeocode(
    String direccionFormateada,
    Double latitud,
    Double longitud
) {}
