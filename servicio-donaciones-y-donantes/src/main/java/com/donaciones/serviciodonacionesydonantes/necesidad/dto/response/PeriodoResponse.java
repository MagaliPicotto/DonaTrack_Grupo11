package com.donaciones.serviciodonacionesydonantes.necesidad.dto.response;

import java.time.LocalDate;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.PeriodoNecesidad;

public record PeriodoResponse(
    LocalDate inicioPeriodo,
    LocalDate finPeriodo,
    float cantidadSolicitada,
    float cantidadCubierta,
    boolean satisfecho
) {
    public static PeriodoResponse de(PeriodoNecesidad periodo) {
        return new PeriodoResponse(
            periodo.getInicioPeriodo(),
            periodo.getFinPeriodo(),
            periodo.getCantidadSolicitada(),
            periodo.cantidadCubierta(),
            periodo.estaSatisfecha()
        );
    }
}
