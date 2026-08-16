package com.logistica.servicio_logistica.ruta.dto;

import java.time.LocalDate;
import java.util.List;

public record CrearRutaRequest(
    String patenteCamion,
    LocalDate fecha,
    List<Long> idEntregas
) {}