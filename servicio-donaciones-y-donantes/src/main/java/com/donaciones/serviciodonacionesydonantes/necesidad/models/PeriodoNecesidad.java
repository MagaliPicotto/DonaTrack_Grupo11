package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;

public class PeriodoNecesidad {
    private Integer id;
    private LocalDate inicioPeriodo;
    private TipoPeriodo tipoPeriodo;
    private List<DonacionIndependiente> segmentosPeriodo;
    private float cantidadSolicitada;

    public PeriodoNecesidad(LocalDate inicioPeriodo, TipoPeriodo tipoPeriodo, List<DonacionIndependiente> segmentosPeriodo,
        float cantidadSolicitada) {
        this.inicioPeriodo = inicioPeriodo;
        this.tipoPeriodo = tipoPeriodo;
        this.segmentosPeriodo = segmentosPeriodo != null ? segmentosPeriodo : new ArrayList<>();
        this.cantidadSolicitada = cantidadSolicitada;
    }

    public PeriodoNecesidad(TipoPeriodo tipoPeriodo, float cantidad) {
        this.tipoPeriodo = tipoPeriodo;
        this.cantidadSolicitada = cantidad;
        this.inicioPeriodo = LocalDate.now();
        this.segmentosPeriodo = new ArrayList<>();
    }

    public Integer getId() {
        return this.id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public LocalDate getInicioPeriodo() {
        return this.inicioPeriodo;
    }

    public void setInicioPeriodo(LocalDate inicioPeriodo) {
        this.inicioPeriodo = inicioPeriodo;
    }

    public TipoPeriodo getTipoPeriodo() {
        return this.tipoPeriodo;
    }

    public void setTipoPeriodo(TipoPeriodo tipoPeriodo) {
        this.tipoPeriodo = tipoPeriodo;
    }

    public List<DonacionIndependiente> getSegmentosPeriodo() {
        return this.segmentosPeriodo;
    }

    public void setSegmentosPeriodo(List<DonacionIndependiente> segmentosPeriodo) {
        this.segmentosPeriodo = segmentosPeriodo;
    }

    public float getCantidadSolicitada() {
        return this.cantidadSolicitada;
    }

    public void setCantidadSolicitada(float cantidadSolicitada) {
        this.cantidadSolicitada = cantidadSolicitada;
    }

    public float cantidadCubierta() {
        return (float) this.segmentosPeriodo.stream()
                .mapToDouble(DonacionIndependiente::cantidadTotal)
                .sum();
    }

    public boolean satisfecha() {
        return this.cantidadCubierta() >= this.cantidadSolicitada;
    }

    public LocalDate calcularFinPeriodo() {
        return switch (this.tipoPeriodo) {
            case SEMANAL -> this.inicioPeriodo.plusWeeks(1);
            case MENSUAL -> this.inicioPeriodo.plusMonths(1);
            case ANUAL -> this.inicioPeriodo.plusYears(1);
        };
    }
}
