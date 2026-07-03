package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.bien.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;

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
        return this.periodoActual != null && this.periodoActual.estaSatisfecha();
    }

    @Override
    public float cantidadCubierta() {
        return this.periodoActual == null ? 0 : this.periodoActual.cantidadCubierta();
    }

    @Override
    public float getCantidadSolicitada() {
        return this.periodoActual == null ? 0 : this.periodoActual.getCantidadSolicitada();
    }

    public void agregarAsignacion(Asignacion asignacion) {
        if (this.periodoActual == null) {
            return;
        }
        this.periodoActual.agregarAsignacion(asignacion);
        actualizarEstado();
    }

    @Override
    public void asignarSegmento(DonacionIndependiente segmento) {
        if (segmento == null) {
            return;
        }
        agregarAsignacion(new Asignacion(segmento, null, this));
    }

    public boolean estaSatisfechaPeriodo(PeriodoNecesidad periodo) {
        return periodo != null && periodo.estaSatisfecha();
    }

    public void finalizarPeriodo() {
        if (this.periodoActual == null) {
            return;
        }

        this.historialPeriodos.add(this.periodoActual);
        this.periodoActual = new PeriodoNecesidad(
            this.periodoActual.calcularFinPeriodo().plusDays(1),
            this.periodoActual.getPeriodo(),
            new ArrayList<>(),
            this.periodoActual.getCantidadSolicitada()
        );
        actualizarEstado();
    }

    public List<PeriodoNecesidad> getHistorialPeriodos() {
        return this.historialPeriodos;
    }

    public void setHistorialPeriodos(List<PeriodoNecesidad> historialPeriodos) {
        this.historialPeriodos = historialPeriodos != null ? historialPeriodos : new ArrayList<>();
    }

    public PeriodoNecesidad getPeriodoActual() {
        return this.periodoActual;
    }

    public void setPeriodoActual(PeriodoNecesidad periodoActual) {
        this.periodoActual = periodoActual;
        actualizarEstado();
    }
}
