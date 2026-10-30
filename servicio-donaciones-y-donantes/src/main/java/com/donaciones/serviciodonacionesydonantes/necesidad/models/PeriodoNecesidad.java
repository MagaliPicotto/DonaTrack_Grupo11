package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Tabla {@code donaciones.periodo_necesidad}: una fila por período, el actual y los ya cerrados. */
@Entity
@Table(name = "periodo_necesidad")
public class PeriodoNecesidad {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_periodo")
    private Integer id;

    // EAGER: el dueño ya está cargado en la sesión, así que no cuesta una consulta y evita proxies sin sesión.
    @JsonIgnore
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_necesidad", nullable = false)
    private NecesidadRecurrente necesidad;

    @Column(name = "inicio_periodo", nullable = false)
    private LocalDate inicioPeriodo;

    @Column(name = "fin_periodo", nullable = false)
    private LocalDate finPeriodo;

    @Column(name = "cantidad_solicitada", nullable = false, columnDefinition = "numeric")
    private float cantidadSolicitada;

    // Copia de lo cubierto al último guardado (y, en un período cerrado, el valor final).
    // La cobertura vigente sale de cantidadCubierta(), que consulta las asignaciones.
    @Column(name = "cantidad_cubierta", nullable = false, columnDefinition = "numeric")
    private float cantidadCubierta;

    /** Requerido por JPA. */
    protected PeriodoNecesidad() {
    }

    public PeriodoNecesidad(NecesidadRecurrente necesidad, LocalDate inicioPeriodo, TipoPeriodo tipoPeriodo,
            float cantidadSolicitada) {
        this.necesidad = necesidad;
        this.inicioPeriodo = inicioPeriodo;
        this.finPeriodo = tipoPeriodo.calcularFin(inicioPeriodo);
        this.cantidadSolicitada = cantidadSolicitada;
    }

    public Integer getId() {
        return this.id;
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

    /** Lo que quedó guardado en {@code cantidad_cubierta} la última vez. */
    public float cantidadCubiertaRegistrada() {
        return this.cantidadCubierta;
    }

    /** Guarda en la columna lo que hoy está cubierto. */
    public void actualizarCantidadCubierta() {
        this.cantidadCubierta = cantidadCubierta();
    }

    public boolean estaSatisfecha() {
        return cantidadCubierta() >= this.cantidadSolicitada;
    }
}
