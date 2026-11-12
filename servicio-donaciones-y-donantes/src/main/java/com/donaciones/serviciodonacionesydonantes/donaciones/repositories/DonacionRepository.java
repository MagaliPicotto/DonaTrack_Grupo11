package com.donaciones.serviciodonacionesydonantes.donaciones.repositories;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;

/** Acceso a {@code donaciones.donacion}. */
public interface DonacionRepository {

    /** Inserta si es nueva (sin id) o actualiza si ya existe. Persiste también sus segmentos. */
    Donacion guardar(Donacion donacion);

    Optional<Donacion> buscarPorId(UUID id);

    boolean existePorDonante(UUID idDonante);

    /** Baja lógica: guarda la fecha de baja de la donación (no toca sus segmentos). */
    void darDeBaja(UUID idDonacion, LocalDate fecha);

    void actualizarDescripcion(UUID idDonacion, String descripcion);
}
