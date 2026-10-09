package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.OpcionEntidad;

public record AsignacionesPosiblesGeneradasDto(
    int idDonacion,
    List<OpcionEntidad> opciones
) {
    public AsignacionesPosiblesGeneradasDto(AsignacionesPosibles asignacionesPosibles) {
        this(
            asignacionesPosibles.getDonacion().getId(),
            asignacionesPosibles.getOpcionesEntidades()
        );
    }
}
