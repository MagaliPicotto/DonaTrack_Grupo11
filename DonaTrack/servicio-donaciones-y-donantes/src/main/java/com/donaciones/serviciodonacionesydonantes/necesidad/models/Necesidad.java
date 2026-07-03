package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.bien.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;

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

    public float getCantidadCubierta() {
        return cantidadCubierta();
    }

    public abstract float cantidadCubierta();

    public abstract float getCantidadSolicitada();

    public abstract void agregarAsignacion(Asignacion asignacion);

    public abstract void asignarSegmento(DonacionIndependiente segmento);

    public abstract boolean estaSatisfecha();

    protected void actualizarEstado() {
        this.estadoNecesidad = estaSatisfecha() ? EstadoNecesidad.SATISFECHA : EstadoNecesidad.PENDIENTE;
    }
}
