package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.util.UUID;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;

public abstract class Necesidad {
    protected UUID id;
    protected Subcategoria subcategoria;
    protected String descripcion;
    protected EstadoNecesidad estadoNecesidad;


    public Necesidad(UUID id, Subcategoria subcategoria, String descripcion, EstadoNecesidad estadoNecesidad) {
        this.id = id != null ? id : UUID.randomUUID();
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.estadoNecesidad = estadoNecesidad;
    }

    public Subcategoria getSubcategoria() {
        return this.subcategoria;
    }

    public void setSubcategoria(Subcategoria subcategoria) {
        this.subcategoria = subcategoria;
    }

    public String getDescripcion() {
        return this.descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public EstadoNecesidad getEstadoNecesidad() { return this.estadoNecesidad; }
    public void setEstadoNecesidad(EstadoNecesidad estadoNecesidad) { this.estadoNecesidad = estadoNecesidad; }


    public abstract float getCantidadCubierta();

    public abstract float getCantidadSolicitada();

    public abstract void asignarSegmento(DonacionIndependiente segmento);

    public abstract boolean estaSatisfecha();

    protected void validarCantidad(float cantidad) {
        if (this.subcategoria == null || this.subcategoria.getUnidadMedida() == null
                || !this.subcategoria.getUnidadMedida().admiteCantidad(cantidad)) {
            throw new IllegalArgumentException("La cantidad debe ser positiva y entera para la unidad UNIDAD");
        }
    }
}
