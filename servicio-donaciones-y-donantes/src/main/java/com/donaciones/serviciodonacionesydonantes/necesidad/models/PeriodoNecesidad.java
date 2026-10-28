package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class PeriodoNecesidad {
    @JsonIgnore
    private final Necesidad necesidad;
    private final LocalDate inicioPeriodo;
    private LocalDate finPeriodo;
    private float cantidadSolicitada;

    public PeriodoNecesidad(Necesidad necesidad, LocalDate inicioPeriodo, TipoPeriodo tipoPeriodo,
            float cantidadSolicitada) {
        this.necesidad = necesidad;
        this.inicioPeriodo = inicioPeriodo;
        this.finPeriodo = tipoPeriodo.calcularFin(inicioPeriodo);
        this.cantidadSolicitada = cantidadSolicitada;
    }

    public LocalDate getInicioPeriodo() {
        return this.inicioPeriodo;
    }

    public LocalDate getFinPeriodo() {
        return this.finPeriodo;
    }

    public float getCantidadSolicitada() {
        return this.cantidadSolicitada;
    }

    public void setCantidadSolicitada(float cantidadSolicitada) {
        this.cantidadSolicitada = cantidadSolicitada;
    }

    /** Fin (inclusivo) que tendría este período con el tipo dado, manteniendo su inicio. */
    public LocalDate calcularFinPeriodo(TipoPeriodo tipoPeriodo) {
        return tipoPeriodo.calcularFin(this.inicioPeriodo);
    }

    /** Aplica un cambio de tipo de período: se mantiene el inicio y se recalcula el fin. */
    public void recalcularFin(TipoPeriodo tipoPeriodo) {
        this.finPeriodo = calcularFinPeriodo(tipoPeriodo);
    }

    public boolean contiene(LocalDate fecha) {
        return !fecha.isBefore(this.inicioPeriodo) && !fecha.isAfter(this.finPeriodo);
    }

    /** Lo asignado a la necesidad con fecha de asignación dentro de [inicio, fin]. */
    public float cantidadCubierta() {
        return this.necesidad.cantidadAsignada(this.inicioPeriodo, this.finPeriodo);
    }

    public boolean estaSatisfecha() {
        return cantidadCubierta() >= this.cantidadSolicitada;
    }
}
