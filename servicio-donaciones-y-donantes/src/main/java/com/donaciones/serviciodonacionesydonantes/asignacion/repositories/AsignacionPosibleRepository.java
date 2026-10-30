package com.donaciones.serviciodonacionesydonantes.asignacion.repositories;

import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;

/** Acceso a {@code donaciones.asignacion_posible}. */
public interface AsignacionPosibleRepository {

    AsignacionPosible guardar(AsignacionPosible posible);

    List<AsignacionPosible> listarPorDonacion(UUID idDonacion);

    boolean hayPorDonacion(UUID idDonacion);

    void eliminarPorDonacion(UUID idDonacion);
}
