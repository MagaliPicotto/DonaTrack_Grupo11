package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.fasterxml.jackson.annotation.JsonIgnore;

public abstract class Necesidad {
    protected UUID id;
    protected Subcategoria subcategoria;
    protected String descripcion;
    protected boolean activa;

    // Lo cubierto no se guarda en la necesidad: se calcula consultando sus asignaciones.
    @JsonIgnore
    protected final GestorAsignacion gestorAsignacion;

    public Necesidad(UUID id, Subcategoria subcategoria, String descripcion, GestorAsignacion gestorAsignacion) {
        this.id = id;
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.gestorAsignacion = gestorAsignacion;
        this.activa = true;
    }

    public UUID getId() {
        return this.id;
    }

    public Subcategoria getSubcategoria() {
        return this.subcategoria;
    }

    public String getDescripcion() {
        return this.descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isActiva() {
        return this.activa;
    }

    public void desactivar() {
        this.activa = false;
    }

    public abstract void reactivar();

    public abstract float getCantidadSolicitada();

    public abstract float cantidadCubierta();

    public abstract boolean estaSatisfecha();

    /** Activa y vigente en la fecha dada: puede recibir una donación. */
    public abstract boolean esElegible(LocalDate hoy);

    /** Suma lo asignado a esta necesidad; desde/hasta (inclusivos) pueden ser null para no acotar. */
    protected float cantidadAsignada(LocalDate desde, LocalDate hasta) {
        return this.gestorAsignacion.cantidadAsignada(this, desde, hasta);
    }

    protected void validarCantidad(float cantidad) {
        if (this.subcategoria == null || this.subcategoria.getUnidadMedida() == null
                || !this.subcategoria.getUnidadMedida().admiteCantidad(cantidad)) {
            throw new SolicitudInvalidaException("La cantidad debe ser positiva y entera para la unidad UNIDAD");
        }
    }
}
