package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;

public class PeriodoNecesidad {
    private LocalDate inicioPeriodo;
    private TipoPeriodo periodo;
    private List<Asignacion> asignaciones;
    private float cantidadSolicitada;

    public PeriodoNecesidad(LocalDate inicioPeriodo, TipoPeriodo periodo, List<Asignacion> asignaciones,
        float cantidadSolicitada) {
        this.inicioPeriodo = inicioPeriodo;
        this.periodo = periodo;
        this.asignaciones = asignaciones != null ? asignaciones : new ArrayList<>();
        this.cantidadSolicitada = cantidadSolicitada;
    }

    public PeriodoNecesidad(TipoPeriodo periodo, float cantidadSolicitada) {
        this(LocalDate.now(), periodo, new ArrayList<>(), cantidadSolicitada);
    }

    public LocalDate getInicioPeriodo() {
        return this.inicioPeriodo;
    }

    public void setInicioPeriodo(LocalDate inicioPeriodo) {
        this.inicioPeriodo = inicioPeriodo;
    }

    public TipoPeriodo getPeriodo() {
        return this.periodo;
    }

    public void setPeriodo(TipoPeriodo periodo) {
        this.periodo = periodo;
    }

    public List<Asignacion> getAsignaciones() {
        return this.asignaciones;
    }

    public void setAsignaciones(List<Asignacion> asignaciones) {
        this.asignaciones = asignaciones != null ? asignaciones : new ArrayList<>();
    }

    public float getCantidadSolicitada() {
        return this.cantidadSolicitada;
    }

    public void setCantidadSolicitada(float cantidadSolicitada) {
        this.cantidadSolicitada = cantidadSolicitada;
    }

    public void agregarAsignacion(Asignacion asignacion) {
        if (asignacion != null) {
            this.asignaciones.add(asignacion);
        }
    }

    public float cantidadCubierta() {
        return (float) this.asignaciones.stream()
            .map(Asignacion::getDonacion)
            .filter(java.util.Objects::nonNull)
            .mapToDouble(DonacionIndependiente::cantidadTotal)
            .sum();
    }

    public boolean estaSatisfecha() {
        return cantidadCubierta() >= this.cantidadSolicitada;
    }

    public LocalDate calcularFinPeriodo() {
        return switch (this.periodo) {
            case SEMANAL -> this.inicioPeriodo.plusWeeks(1);
            case MENSUAL -> this.inicioPeriodo.plusMonths(1);
            case ANUAL -> this.inicioPeriodo.plusYears(1);
        };
    }
}
