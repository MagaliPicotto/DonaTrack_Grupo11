package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;

public class NecesidadRecurrente extends Necesidad {
    private List<PeriodoNecesidad> historialPeriodos;
    private PeriodoNecesidad periodoActual;

    public NecesidadRecurrente(UUID id, Subcategoria subcategoria, String descripcion, PeriodoNecesidad periodoActual) {
    super(id, subcategoria, descripcion, EstadoNecesidad.PENDIENTE);
    if (periodoActual == null) {
        throw new IllegalArgumentException("El período actual es obligatorio");
    }
    validarCantidad(periodoActual.getCantidadSolicitada());
    this.periodoActual = periodoActual;
    this.historialPeriodos = new ArrayList<>();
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
        if (periodoActual == null) {
            throw new IllegalArgumentException("El período actual es obligatorio");
        }
        validarCantidad(periodoActual.getCantidadSolicitada());
        this.periodoActual = periodoActual;
    }
}
