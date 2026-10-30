package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;

public record AsignacionesPosiblesGeneradasDto(
    UUID idDonacion,
    List<OpcionAsignacionResponse> opciones
) {
    public static AsignacionesPosiblesGeneradasDto de(UUID idDonacion, List<AsignacionPosible> opciones) {
        return new AsignacionesPosiblesGeneradasDto(
            idDonacion,
            opciones.stream().map(OpcionAsignacionResponse::de).toList()
        );
    }
}
