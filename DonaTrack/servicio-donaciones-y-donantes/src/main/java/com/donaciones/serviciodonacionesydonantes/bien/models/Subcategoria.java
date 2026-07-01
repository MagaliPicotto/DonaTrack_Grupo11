package com.donaciones.serviciodonacionesydonantes.bien.models;

public class Subcategoria {

    private String nombre;
    private Categoria categoria;
    private Unidad unidad;

    public Subcategoria(String nombre, Categoria categoria, Unidad unidad){
    this.nombre = nombre;
    this.categoria = categoria;
    this.unidad = unidad;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Unidad getUnidad() {
        return unidad;
    }

    public void setUnidad(Unidad unidad) {
        this.unidad = unidad;
    }
}