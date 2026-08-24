package com.donaciones.serviciodonacionesydonantes.categoria.models;

import java.util.ArrayList;
import java.util.List;

public class Categoria {
    private String nombre;
    private final List<Subcategoria> subcategorias;

    public Categoria(String nombre, List<Subcategoria> subcategorias) {
        this.nombre = nombre;
        this.subcategorias = subcategorias != null ? 
                            subcategorias : new ArrayList<>();
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public List<Subcategoria> getSubcategorias() {
        return subcategorias;
    }

    public void agregarSubcategoria(Subcategoria subcategoria) {
        this.subcategorias.add(subcategoria);
    }
}
