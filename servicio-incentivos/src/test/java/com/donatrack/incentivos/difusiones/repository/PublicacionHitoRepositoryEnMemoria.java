package com.donatrack.incentivos.difusiones.repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.donatrack.incentivos.difusiones.dominio.PublicacionHito;

/** Doble del repositorio para tests sin base de datos (mantiene el orden de creación). */
public class PublicacionHitoRepositoryEnMemoria implements PublicacionHitoRepository {

    private final Map<UUID, PublicacionHito> publicaciones = new LinkedHashMap<>();

    @Override
    public PublicacionHito save(PublicacionHito publicacion) {
        publicaciones.put(publicacion.getId(), publicacion);
        return publicacion;
    }

    @Override
    public Optional<PublicacionHito> findById(UUID id) {
        return Optional.ofNullable(publicaciones.get(id));
    }

    @Override
    public List<PublicacionHito> findAllByOrderByFechaCreacionAsc() {
        return new ArrayList<>(publicaciones.values());
    }
}
