package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Tabla {@code donaciones.historial_estado_donacion}. Cada cambio es una fila con id propio.
 * La columna {@code estado} la escribe Hibernate según la subclase.
 */
@Entity
@Table(name = "historial_estado_donacion")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "estado", discriminatorType = DiscriminatorType.STRING, length = 30)
public abstract class EstadoDonacion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_historial")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_donacion_independiente", nullable = false)
    private DonacionIndependiente donacion;

    @Column(name = "fecha_cambio", nullable = false)
    private LocalDateTime fechaCambio;

    /** Requerido por JPA. */
    protected EstadoDonacion() {
    }

    public EstadoDonacion(LocalDateTime fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public UUID getId() {
        return this.id;
    }

    public LocalDateTime getFechaCambio() {
        return this.fechaCambio;
    }

    /** La fija {@link DonacionIndependiente} al pasar a este estado. */
    public void asignarDonacion(DonacionIndependiente donacion) {
        this.donacion = donacion;
    }

    /** Si este instante no es posterior al anterior, lo corre un milisegundo. */
    void asegurarPosteriorA(LocalDateTime anterior) {
        if (anterior != null && (this.fechaCambio == null || !this.fechaCambio.isAfter(anterior))) {
            this.fechaCambio = anterior.plus(1, ChronoUnit.MILLIS);
        }
    }
}
