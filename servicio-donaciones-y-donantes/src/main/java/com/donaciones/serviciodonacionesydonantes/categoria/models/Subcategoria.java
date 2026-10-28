package com.donaciones.serviciodonacionesydonantes.categoria.models;

public class Subcategoria {
    private Integer id;
    private String nombre;
    private UnidadMedida unidadMedida;

    public Subcategoria(String nombre, UnidadMedida unidadMedida) {
        this.nombre = nombre;
        this.unidadMedida = unidadMedida;
    }

    public Integer getId() {
        return this.id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public UnidadMedida getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(UnidadMedida unidadMedida) {
        this.unidadMedida = unidadMedida;
    }

    public boolean compararCon(Subcategoria otra) {
        if (otra == null) {
            return false;
        }

        boolean mismoNombre = this.nombre != null && this.nombre.equals(otra.nombre);
        boolean mismaUnidad = this.unidadMedida == otra.unidadMedida;

        return mismoNombre && mismaUnidad;
    }
}
