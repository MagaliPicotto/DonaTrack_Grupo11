package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.bien.models.Subcategoria;

public abstract class Necesidad {
    protected int id;
    protected Subcategoria subcategoria;
    protected String descripcion;
    protected EstadoNecesidad estadoNecesidad;

    public Necesidad(int id, Subcategoria subcategoria, String descripcion) {
        this.id = id;
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.estadoNecesidad = EstadoNecesidad.PENDIENTE;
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

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public EstadoNecesidad getEstadoNecesidad() {
        actualizarEstado();
        return this.estadoNecesidad;
    }

    public void setEstadoNecesidad(EstadoNecesidad estadoNecesidad) {
        this.estadoNecesidad = estadoNecesidad;
    }

    public abstract float cantidadCubierta();

    public abstract boolean estaSatisfecha();

    public abstract void agregarAsignacion(Asignacion asignacion);

    public abstract float getCantidadSolicitada();

    protected void actualizarEstado() {
        this.estadoNecesidad = estaSatisfecha() ? EstadoNecesidad.SATISFECHA : EstadoNecesidad.PENDIENTE;
    }
}
