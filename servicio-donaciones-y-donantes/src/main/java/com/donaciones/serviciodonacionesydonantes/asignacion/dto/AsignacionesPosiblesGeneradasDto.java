package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;

public record AsignacionesPosiblesGeneradasDto(
    UUID idDonacion,
    List<OpcionAsignacionResponse> opciones
) {
    public AsignacionesPosiblesGeneradasDto(AsignacionesPosibles asignacionesPosibles) {
        this(
            asignacionesPosibles.getDonacion().getId(),
            asignacionesPosibles.getOpcionesEntidades().stream().map(OpcionAsignacionResponse::de).toList()
        );
    }
}
