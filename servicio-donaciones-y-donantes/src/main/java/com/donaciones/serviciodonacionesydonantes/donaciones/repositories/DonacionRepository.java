package com.donaciones.serviciodonacionesydonantes.donaciones.repositories;

import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;

/** Acceso a {@code donaciones.donacion}. */
public interface DonacionRepository {

    /** Inserta si es nueva (sin id) o actualiza si ya existe. Persiste también sus segmentos. */
    Donacion guardar(Donacion donacion);

    Optional<Donacion> buscarPorId(UUID id);

    boolean existePorDonante(UUID idDonante);
}
