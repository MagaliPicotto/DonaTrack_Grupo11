package com.donaciones.serviciodonacionesydonantes.models.necesidadModel;

import com.donaciones.serviciodonacionesydonantes.models.categoriaModel.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;


public abstract class Necesidad {
    protected Subcategoria subcategoria;
    protected String descripcion;

    public Necesidad(Subcategoria subcategoria, String descripcion) {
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

    public abstract float cantidadCubierta();

    public abstract float getCantidadSolicitada();

    public abstract void asignarSegmento(DonacionIndependiente segmento);

    public abstract boolean satisfecha();
}
