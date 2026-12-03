package com.donaciones.serviciodonacionesydonantes.categoria.services;

import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.categoria.dto.CategoriaDto;
import com.donaciones.serviciodonacionesydonantes.categoria.dto.SubcategoriaDto;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.DatoRequerido;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.categoria.repositories.CategoriaRepository;
import com.donaciones.serviciodonacionesydonantes.categoria.repositories.SubcategoriaRepository;

@Service
public class GestorCategoria {
    private final CategoriaRepository categoriaRepository;
    private final SubcategoriaRepository subcategoriaRepository;

    public GestorCategoria(CategoriaRepository categoriaRepository, SubcategoriaRepository subcategoriaRepository) {
        this.categoriaRepository = categoriaRepository;
        this.subcategoriaRepository = subcategoriaRepository;
    }

    public List<Categoria> getCategorias() {
        return Collections.unmodifiableList(categoriaRepository.buscarTodas());
    }

    public void agregarCategoria(Categoria categoria) {
        categoriaRepository.guardar(categoria);
    }

    public Categoria crearCategoria(CategoriaDto dto) {
        if (categoriaRepository.existePorNombre(dto.getNombre())) {
            return null;
        }

        return categoriaRepository.guardar(new Categoria(dto.getNombre()));
    }

    public Categoria obtenerPorNombre(String nombre) {
        return categoriaRepository.buscarPorNombre(nombre).orElse(null);
    }

    public Subcategoria agregarSubcategoria(String nombreCategoria, SubcategoriaDto dto) {
        Categoria categoria = obtenerPorNombre(nombreCategoria);
        if (categoria == null) {
            return null;
        }
        if (subcategoriaRepository.buscarPorNombre(dto.getNombre()).isPresent()) {
            return null;
        }

        Subcategoria subcategoria = new Subcategoria(
            dto.getNombre(),
            UnidadMedida.valueOf(dto.getUnidadMedida().toUpperCase()),
            dto.getDatoRequerido() == null || dto.getDatoRequerido().isBlank() ? null
                : DatoRequerido.valueOf(dto.getDatoRequerido().trim().toUpperCase())
        );
        subcategoria.asignarCategoria(categoria);
        return subcategoriaRepository.guardar(subcategoria);
    }

    /** Todas las subcategorías de todas las categorías (cada una con su categoría y unidad de medida). */
    public List<Subcategoria> obtenerTodasLasSubcategorias() {
        return subcategoriaRepository.listarTodas();
    }

    public List<Subcategoria> obtenerSubcategorias(String nombreCategoria) {
        if (obtenerPorNombre(nombreCategoria) == null) {
            return null;
        }

        return subcategoriaRepository.listarPorCategoria(nombreCategoria);
    }

    public Subcategoria buscarSubcategoriaPorNombre(String nombreSubcategoria) {
        return subcategoriaRepository.buscarPorNombre(nombreSubcategoria)
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe la subcategoria: " + nombreSubcategoria));
    }
}
