package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;

public class NecesidadRecurrente extends Necesidad {
    private final List<PeriodoNecesidad> historialPeriodos;
    private PeriodoNecesidad periodoActual;
    private TipoPeriodo tipoPeriodo;

    public NecesidadRecurrente(UUID id, Subcategoria subcategoria, String descripcion, TipoPeriodo tipoPeriodo,
            LocalDate inicioPrimerPeriodo, float cantidadSolicitada, GestorAsignacion gestorAsignacion) {
        super(id, subcategoria, descripcion, gestorAsignacion);
        if (tipoPeriodo == null || inicioPrimerPeriodo == null) {
            throw new SolicitudInvalidaException("El tipo de período y el inicio son obligatorios");
        }
        validarCantidad(cantidadSolicitada);
        this.tipoPeriodo = tipoPeriodo;
        this.historialPeriodos = new ArrayList<>();
        this.periodoActual = new PeriodoNecesidad(this, inicioPrimerPeriodo, tipoPeriodo, cantidadSolicitada);
    }

    @Override
    public boolean estaSatisfecha() {
        return this.periodoActual.estaSatisfecha();
    }

    public boolean estaSatisfechaPeriodo(PeriodoNecesidad periodo) {
        return periodo.estaSatisfecha();
    }

    @Override
    public float cantidadCubierta() {
        return this.periodoActual.cantidadCubierta();
    }

    @Override
    public float getCantidadSolicitada() {
        return this.periodoActual.getCantidadSolicitada();
    }

    /** Modifica solo el período actual; los períodos nuevos replican la cantidad del último. */
    public void setCantidadSolicitada(float cantidadSolicitada) {
        validarCantidad(cantidadSolicitada);
        this.periodoActual.setCantidadSolicitada(cantidadSolicitada);
    }

    /** El nuevo tipo rige ya: se mantiene el inicio del período actual y se recalcula su fin. */
    public void cambiarTipoPeriodo(TipoPeriodo nuevoTipo) {
        if (nuevoTipo == null) {
            throw new SolicitudInvalidaException("El tipo de período es obligatorio");
        }
        this.tipoPeriodo = nuevoTipo;
        this.periodoActual.recalcularFin(nuevoTipo);
    }

    public void verificarFinPeriodo() {
        verificarFinPeriodo(LocalDate.now());
    }

    /**
     * Si el período actual ya terminó, lo archiva y pasa al período del ciclo que contiene {@code hoy}.
     * Una necesidad desactivada no se toca: queda como está por si se reactiva.
     */
    public void verificarFinPeriodo(LocalDate hoy) {
        if (!this.activa || !hoy.isAfter(this.periodoActual.getFinPeriodo())) {
            return;
        }
        guardarPeriodoEnHistorial(this.periodoActual);
        iniciarNuevoPeriodo(hoy);
    }

    public void iniciarNuevoPeriodo() {
        iniciarNuevoPeriodo(LocalDate.now());
    }

    // Avanza ciclo a ciclo (sin guardar los intermedios) hasta el período que contiene hoy.
    private void iniciarNuevoPeriodo(LocalDate hoy) {
        PeriodoNecesidad nuevo = periodoSiguiente(this.periodoActual);
        while (hoy.isAfter(nuevo.getFinPeriodo())) {
            nuevo = periodoSiguiente(nuevo);
        }
        this.periodoActual = nuevo;
    }

    private PeriodoNecesidad periodoSiguiente(PeriodoNecesidad anterior) {
        return new PeriodoNecesidad(
            this,
            anterior.getFinPeriodo().plusDays(1),
            this.tipoPeriodo,
            anterior.getCantidadSolicitada()
        );
    }

    private void guardarPeriodoEnHistorial(PeriodoNecesidad periodo) {
        this.historialPeriodos.add(periodo);
    }

    @Override
    public boolean esElegible(LocalDate hoy) {
        verificarFinPeriodo(hoy);
        return this.activa && this.periodoActual.contiene(hoy);
    }

    @Override
    public void reactivar() {
        reactivar(LocalDate.now());
    }

    /** Retoma el período si sigue vigente; si ya venció lo archiva y salta al período de hoy. */
    public void reactivar(LocalDate hoy) {
        this.activa = true;
        verificarFinPeriodo(hoy);
    }

    public List<PeriodoNecesidad> getHistorialPeriodos() {
        return this.historialPeriodos;
    }

    public PeriodoNecesidad getPeriodoActual() {
        return this.periodoActual;
    }

    public TipoPeriodo getTipoPeriodo() {
        return this.tipoPeriodo;
    }
}
