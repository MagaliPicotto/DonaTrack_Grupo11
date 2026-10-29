package com.donaciones.serviciodonacionesydonantes.bien.repositories;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;

/** Acceso a {@code donaciones.bien} sin distinguir perecedero o usable. */
public interface BienRepository {

    /** Inserta si es nuevo (sin id) o actualiza si ya existe. Devuelve la instancia gestionada. */
    Bien guardar(Bien bien);

    Optional<Bien> buscarPorId(UUID id);

    List<Bien> buscarTodas();
}
