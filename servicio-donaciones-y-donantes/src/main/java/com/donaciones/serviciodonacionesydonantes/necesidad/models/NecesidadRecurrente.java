package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/** Tabla {@code donaciones.necesidad_recurrente} (une con {@code necesidad} por id_necesidad). */
@Entity
@Table(name = "necesidad_recurrente")
@DiscriminatorValue("RECURRENTE")
@PrimaryKeyJoinColumn(name = "id_necesidad")
public class NecesidadRecurrente extends Necesidad {
    // Todos los períodos (cerrados + actual) están en periodo_necesidad. El historial es el resto sin el actual.
    @OneToMany(mappedBy = "necesidad", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @OrderBy("inicioPeriodo ASC")
    private List<PeriodoNecesidad> periodos = new ArrayList<>();

    // Sin cascade: el período actual siempre está también en "periodos", que es quien lo guarda.
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "periodo_actual")
    private PeriodoNecesidad periodoActual;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "tipo_periodo", nullable = false)
    private TipoPeriodo tipoPeriodo;

    /** Requerido por JPA. */
    protected NecesidadRecurrente() {
    }

    public NecesidadRecurrente(UUID id, Subcategoria subcategoria, String descripcion, TipoPeriodo tipoPeriodo,
            LocalDate inicioPrimerPeriodo, float cantidadSolicitada, GestorAsignacion gestorAsignacion) {
        super(id, subcategoria, descripcion, gestorAsignacion);
        if (tipoPeriodo == null || inicioPrimerPeriodo == null) {
            throw new SolicitudInvalidaException("El tipo de período y el inicio son obligatorios");
        }
        validarCantidad(cantidadSolicitada);
        this.tipoPeriodo = tipoPeriodo;
        this.periodoActual = new PeriodoNecesidad(this, inicioPrimerPeriodo, tipoPeriodo, cantidadSolicitada);
        this.periodos.add(this.periodoActual);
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
        cerrarPeriodo(this.periodoActual);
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
        this.periodos.add(nuevo);
    }

    private PeriodoNecesidad periodoSiguiente(PeriodoNecesidad anterior) {
        return new PeriodoNecesidad(
            this,
            anterior.getFinPeriodo().plusDays(1),
            this.tipoPeriodo,
            anterior.getCantidadSolicitada()
        );
    }

    // El período no se mueve de lista: queda en "periodos" y deja de ser el actual.
    // Antes de cerrarlo se fija en su columna lo que llegó a cubrir.
    private void cerrarPeriodo(PeriodoNecesidad periodo) {
        sincronizarCobertura(periodo);
    }

    @Override
    public void sincronizarCobertura() {
        sincronizarCobertura(this.periodoActual);
    }

    private void sincronizarCobertura(PeriodoNecesidad periodo) {
        if (this.gestorAsignacion != null) {
            periodo.actualizarCantidadCubierta();
        }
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

    /** Períodos ya cerrados, del más viejo al más nuevo (el actual no está incluido). */
    public List<PeriodoNecesidad> getHistorialPeriodos() {
        return this.periodos.stream().filter(p -> !esElActual(p)).toList();
    }

    public PeriodoNecesidad getPeriodoActual() {
        return this.periodoActual;
    }

    public TipoPeriodo getTipoPeriodo() {
        return this.tipoPeriodo;
    }

    // Por identidad mientras no tienen id; por id cuando vienen de la base.
    private boolean esElActual(PeriodoNecesidad periodo) {
        return periodo == this.periodoActual
            || (periodo.getId() != null && periodo.getId().equals(this.periodoActual.getId()));
    }
}
