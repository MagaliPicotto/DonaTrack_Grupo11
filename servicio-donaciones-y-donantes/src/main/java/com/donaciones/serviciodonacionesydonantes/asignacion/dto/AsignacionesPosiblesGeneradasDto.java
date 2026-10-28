package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;

public record AsignacionesPosiblesGeneradasDto(
    int idDonacion,
    List<OpcionAsignacionResponse> opciones
) {
    public AsignacionesPosiblesGeneradasDto(AsignacionesPosibles asignacionesPosibles) {
        this(
            asignacionesPosibles.getDonacion().getId(),
            asignacionesPosibles.getOpcionesEntidades().stream().map(OpcionAsignacionResponse::de).toList()
        );
    }
}
