package com.donaciones.serviciodonacionesydonantes.categoria.repositories;

import java.util.List;
import java.util.Optional;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

/** Acceso a {@code donaciones.subcategoria}. El nombre es único en toda la tabla. */
public interface SubcategoriaRepository {

    /** Inserta si es nueva (sin id) o actualiza si ya existe. Devuelve la instancia gestionada. */
    Subcategoria guardar(Subcategoria subcategoria);

    Optional<Subcategoria> buscarPorId(Integer id);

    /** Busca en todas las categorías. Ignora mayúsculas. */
    Optional<Subcategoria> buscarPorNombre(String nombre);

    /** Todas las subcategorías con su categoría, ordenadas por categoría y nombre (una sola consulta). */
    List<Subcategoria> listarTodas();

    /** Subcategorías de una categoría, por nombre de categoría. Ignora mayúsculas. */
    List<Subcategoria> listarPorCategoria(String nombreCategoria);
}
