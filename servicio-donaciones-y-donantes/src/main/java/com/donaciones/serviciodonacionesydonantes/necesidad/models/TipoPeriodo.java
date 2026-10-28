package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(example = "MENSUAL")
public enum TipoPeriodo {
    SEMANAL,
    QUINCENAL,
    MENSUAL,
    TRIMESTRAL,
    SEMESTRAL,
    ANUAL;

    public LocalDate calcularFin(LocalDate inicio) {
        return switch (this) {
            case SEMANAL -> inicio.plusWeeks(1).minusDays(1);
            case QUINCENAL -> inicio.getDayOfMonth() <= 15
                ? inicio.withDayOfMonth(15)
                : inicio.withDayOfMonth(inicio.lengthOfMonth());
            case MENSUAL -> inicio.plusMonths(1).minusDays(1);
            case TRIMESTRAL -> inicio.plusMonths(3).minusDays(1);
            case SEMESTRAL -> inicio.plusMonths(6).minusDays(1);
            case ANUAL -> inicio.plusYears(1).minusDays(1);
        };
    }
}
