package com.donaciones.serviciodonacionesydonantes.persona.repositories;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

/**
 * Operaciones comunes a cualquier tipo de persona. Las búsquedas por documento ignoran mayúsculas
 * (igual que las comparaciones que hoy hacen los services en memoria).
 */
public interface BasePersonaRepository<T extends Persona> {

    /** Inserta si es nueva (sin id) o actualiza si ya existe. Devuelve la instancia gestionada. */
    T guardar(T persona);

    Optional<T> buscarPorId(UUID id);

    List<T> buscarTodas();

    Optional<T> buscarPorDocumento(TipoDocumento tipo, String detalle);

    /** Busca solo por número, sin tipo (así buscan hoy el CUIT de las entidades y el documento de las personas humanas). */
    Optional<T> buscarPorNumeroDocumento(String detalle);

    boolean existePorDocumento(TipoDocumento tipo, String detalle);

    void eliminar(T persona);

    /** @return {@code false} si no existía una persona de este tipo con ese id. */
    boolean eliminarPorId(UUID id);
}
