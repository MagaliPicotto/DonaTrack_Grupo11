package com.donaciones.serviciodonacionesydonantes.asignacion.repositories;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;

/** Acceso a {@code donaciones.asignacion}. */
public interface AsignacionRepository {

    Asignacion guardar(Asignacion asignacion);

    List<Asignacion> listar();

    Optional<Asignacion> buscarPorDonacion(UUID idDonacion);

    /** Asignaciones de varias donaciones en una sola consulta (con necesidad, entidad y persona jurídica). */
    List<Asignacion> buscarPorDonaciones(java.util.Collection<UUID> idsDonaciones);

    List<Asignacion> listarPorNecesidad(UUID idNecesidad);

    /** Asignaciones de esa entidad con fecha estrictamente posterior a {@code desde}. {@code desde} null no acota. */
    int contarPorEntidadDesde(UUID idEntidad, LocalDateTime desde);
}
