package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/** Tabla {@code donaciones.necesidad_extraordinaria} (une con {@code necesidad} por id_necesidad). */
@Entity
@Table(name = "necesidad_extraordinaria")
@DiscriminatorValue("EXTRAORDINARIA")
@PrimaryKeyJoinColumn(name = "id_necesidad")
public class NecesidadExtraordinaria extends Necesidad {
    @Column(name = "situacion", length = 50)
    private String situacion;

    @Column(name = "cantidad_solicitada", nullable = false, columnDefinition = "numeric")
    private float cantidadSolicitada;

    /** Unidad de la subcategoría al crear la necesidad; la cantidad solicitada se expresa en ella. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "unidad")
    private UnidadMedida unidad;

    /** Requerido por JPA. */
    protected NecesidadExtraordinaria() {
    }

    public NecesidadExtraordinaria(UUID id, Subcategoria subcategoria, String descripcion, float cantidadSolicitada,
            String situacion, GestorAsignacion gestorAsignacion) {
        super(id, subcategoria, descripcion, gestorAsignacion);
        this.situacion = situacion;
        setCantidadSolicitada(cantidadSolicitada);
        this.unidad = subcategoria.getUnidadMedida();
    }

    @Override
    public float cantidadCubierta() {
        return cantidadAsignada(null, null);
    }

    @Override
    public float getCantidadSolicitada() {
        return this.cantidadSolicitada;
    }

    public void setCantidadSolicitada(float cantidadSolicitada) {
        validarCantidad(cantidadSolicitada);
        this.cantidadSolicitada = cantidadSolicitada;
    }

    @Override
    public boolean estaSatisfecha() {
        return cantidadCubierta() >= this.cantidadSolicitada;
    }

    @Override
    public boolean esElegible(LocalDate hoy) {
        return this.activa;
    }

    @Override
    public void reactivar() {
        this.activa = true;
    }

    public String getSituacion() {
        return this.situacion;
    }

    public UnidadMedida getUnidad() {
        return this.unidad;
    }
}
