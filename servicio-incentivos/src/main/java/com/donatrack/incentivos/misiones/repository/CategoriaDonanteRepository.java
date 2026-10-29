package com.donatrack.incentivos.misiones.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;

public interface CategoriaDonanteRepository extends JpaRepository<CategoriaDonante, Long> {

    /** Las categorías en el orden en que el donante las recorre (el del seed). */
    List<CategoriaDonante> findAllByOrderByIdAsc();
}
