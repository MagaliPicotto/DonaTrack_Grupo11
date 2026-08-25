package com.donaciones.serviciodonacionesydonantes.categoria.services;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.categoria.dto.CategoriaDto;
import com.donaciones.serviciodonacionesydonantes.categoria.dto.SubcategoriaDto;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;

@Service
public class GestorCategoria {
    private final List<Categoria> categorias;

    public GestorCategoria() {
        this.categorias = new ArrayList<>();
    }

    public List<Categoria> getCategorias() {
        return Collections.unmodifiableList(categorias);
    }

    public void agregarCategoria(Categoria categoria) {
        categorias.add(categoria);
    }

    public Categoria crearCategoria(CategoriaDto dto) {
        if (obtenerPorNombre(dto.getNombre()) != null) return null;

        Categoria categoria = new Categoria(dto.getNombre(), new ArrayList<>());
        categorias.add(categoria);
        return categoria;
    }

    public Categoria obtenerPorNombre(String nombre) {
        return categorias.stream()
            .filter(c -> c.getNombre().equalsIgnoreCase(nombre))
            .findFirst()
            .orElse(null);
    }

    public Subcategoria agregarSubcategoria(String nombreCategoria, SubcategoriaDto dto) {
        Categoria categoria = obtenerPorNombre(nombreCategoria);
        if (categoria == null) return null;

        Subcategoria subcategoria = new Subcategoria(
            dto.getNombre(),
            UnidadMedida.valueOf(dto.getUnidadMedida().toUpperCase())
        );

        categoria.agregarSubcategoria(subcategoria);
        return subcategoria;
    }

    public List<Subcategoria> obtenerSubcategorias(String nombreCategoria) {
        Categoria categoria = obtenerPorNombre(nombreCategoria);
        if (categoria == null) return null;

        return categoria.getSubcategorias();
    }

    public Subcategoria buscarSubcategoriaPorNombre(String nombreSubcategoria) {
        return categorias.stream()
            .flatMap(categoria -> categoria.getSubcategorias().stream())
            .filter(subcategoria -> subcategoria.getNombre().equalsIgnoreCase(nombreSubcategoria))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe la subcategoria: " + nombreSubcategoria));
    }
}
