package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.categoriaModel.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoPeriodo;

public class NecesidadRecurrente extends Necesidad {
    private List<PeriodoNecesidad> historialPeriodos;
    private PeriodoNecesidad periodoActual;

    public NecesidadRecurrente(int id, Subcategoria subcategoria, String descripcion,
        List<PeriodoNecesidad> historialPeriodos, PeriodoNecesidad periodoActual) {
        super(id, subcategoria, descripcion);
        this.historialPeriodos = historialPeriodos != null ? historialPeriodos : new ArrayList<>();
        this.periodoActual = periodoActual;
    }


    public NecesidadRecurrente(int id, Subcategoria subcategoria, String descripcion, TipoPeriodo tipoPeriodo, float cantidad) {
        super(id, subcategoria, descripcion);
        this.historialPeriodos = new ArrayList<>();
        this.periodoActual = new PeriodoNecesidad(tipoPeriodo, cantidad);
    }

    @Override
    public boolean estaSatisfecha() {
        return this.periodoActual.satisfecha();
    }

    @Override
    public float getCantidadCubierta() {
        return this.periodoActual.cantidadCubierta();
    }

    @Override
    public float getCantidadSolicitada() {
        return this.periodoActual.getCantidadSolicitada();
    }

    @Override
    public void asignarSegmento(DonacionIndependiente segmento) {
        this.periodoActual.getSegmentosPeriodo().add(segmento);
    }

    public boolean satisfechaPeriodo(PeriodoNecesidad periodo) {
        return periodo.satisfecha();
    }

    public void finalizarPeriodo() {
        this.historialPeriodos.add(this.periodoActual);

        this.periodoActual = new PeriodoNecesidad(
                this.periodoActual.calcularFinPeriodo().plusDays(1),
                this.periodoActual.getTipoPeriodo(),
                new ArrayList<>(),
                this.periodoActual.getCantidadSolicitada()
        );
    }

    public List<PeriodoNecesidad> getHistorialPeriodos() {
        return this.historialPeriodos;
    }

    public void setHistorialPeriodos(List<PeriodoNecesidad> historialPeriodos) {
        this.historialPeriodos = historialPeriodos;
    }

    public PeriodoNecesidad getPeriodoActual() {
        return this.periodoActual;
    }

    public void setPeriodoActual(PeriodoNecesidad periodoActual) {
        this.periodoActual = periodoActual;
    }
    
}
