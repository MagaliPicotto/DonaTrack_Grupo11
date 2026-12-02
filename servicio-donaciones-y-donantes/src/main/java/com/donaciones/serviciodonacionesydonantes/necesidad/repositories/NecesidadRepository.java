package com.donaciones.serviciodonacionesydonantes.necesidad.repositories;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;

/**
 * Acceso a {@code donaciones.necesidad} y sus tablas hijas ({@code necesidad_recurrente},
 * {@code necesidad_extraordinaria}, {@code periodo_necesidad}). Las necesidades que devuelve ya vienen
 * con el gestor de asignaciones enganchado, así que calculan su cobertura igual que las creadas en memoria.
 */
public interface NecesidadRepository {

    /**
     * Inserta si es nueva o actualiza si ya existe (por id). Guarda también sus períodos.
     * La necesidad debe tener entidad beneficiaria y subcategoría ya guardadas.
     * Devuelve la instancia gestionada: hay que seguir usando esa, no la que se pasó.
     */
    Necesidad guardar(Necesidad necesidad);

    Optional<Necesidad> buscarPorId(UUID id);

    List<Necesidad> buscarTodas();

    /** Necesidades (activas o no) de una entidad, por id de entidad. */
    List<Necesidad> buscarPorEntidad(UUID idEntidad);

    /** Necesidades de varias entidades en una sola consulta. */
    List<Necesidad> buscarPorEntidades(java.util.Collection<UUID> idsEntidades);

    /** Para el job que cierra períodos vencidos. */
    List<NecesidadRecurrente> buscarRecurrentes();
}
