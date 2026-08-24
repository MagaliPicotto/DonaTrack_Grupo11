package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;

public abstract class Necesidad {
    protected int id;
    protected int idSubcategoria;
    protected String descripcion;
    protected EstadoNecesidad estadoNecesidad;


    public Necesidad(int id, int idSubcategoria, String descripcion, EstadoNecesidad estadoNecesidad) {
        this.id = id;
        this.idSubcategoria = idSubcategoria;
        this.descripcion = descripcion;
        this.estadoNecesidad = estadoNecesidad;
    }

    public int getSubcategoria() {
        return this.idSubcategoria;
    }

    public void setSubcategoria(int idSubcategoria) {
        this.idSubcategoria = idSubcategoria;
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

    public EstadoNecesidad getEstadoNecesidad() { return this.estadoNecesidad; }
    public void setEstadoNecesidad(EstadoNecesidad estadoNecesidad) { this.estadoNecesidad = estadoNecesidad; }


    public abstract float getCantidadCubierta();

    public abstract float getCantidadSolicitada();

    public abstract void asignarSegmento(DonacionIndependiente segmento);

    public abstract boolean estaSatisfecha();
}
