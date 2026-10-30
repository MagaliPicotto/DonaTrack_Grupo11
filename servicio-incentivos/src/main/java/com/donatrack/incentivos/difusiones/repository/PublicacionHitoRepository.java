package com.donatrack.incentivos.difusiones.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.repository.Repository;

import com.donatrack.incentivos.difusiones.dominio.PublicacionHito;

/** Solo los métodos que se usan, para poder reemplazarlo por uno en memoria en los tests. */
public interface PublicacionHitoRepository extends Repository<PublicacionHito, UUID> {

    PublicacionHito save(PublicacionHito publicacion);

    Optional<PublicacionHito> findById(UUID id);

    List<PublicacionHito> findAllByOrderByFechaCreacionAsc();
}
