package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import com.donaciones.serviciodonacionesydonantes.models.categoriaModel.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;


public abstract class Necesidad {
    protected int id;
    protected Subcategoria subcategoria;
    protected String descripcion;

    public Necesidad(int id, Subcategoria subcategoria, String descripcion) {
        this.id = id;
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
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

    public abstract float getCantidadCubierta();

    public abstract float getCantidadSolicitada();

    public abstract void asignarSegmento(DonacionIndependiente segmento);

    public abstract boolean estaSatisfecha();
}
