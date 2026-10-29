package com.donaciones.serviciodonacionesydonantes.categoria.repositories;

import java.util.List;
import java.util.Optional;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Categoria;

/** Acceso a {@code donaciones.categoria}. Las búsquedas por nombre ignoran mayúsculas. */
public interface CategoriaRepository {

    /** Inserta si es nueva (sin id) o actualiza si ya existe. Devuelve la instancia gestionada. */
    Categoria guardar(Categoria categoria);

    Optional<Categoria> buscarPorId(Integer id);

    List<Categoria> buscarTodas();

    Optional<Categoria> buscarPorNombre(String nombre);

    boolean existePorNombre(String nombre);
}
