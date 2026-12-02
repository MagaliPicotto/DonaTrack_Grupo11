package com.donaciones.serviciodonacionesydonantes.asignacion.repositories;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;

/** Doble en memoria para los tests que no levantan Postgres. */
public class AsignacionRepositoryEnMemoria implements AsignacionRepository {

    private final List<Asignacion> realizadas = new ArrayList<>();

    @Override
    public Asignacion guardar(Asignacion asignacion) {
        this.realizadas.add(asignacion);
        return asignacion;
    }

    @Override
    public List<Asignacion> listar() {
        return List.copyOf(this.realizadas);
    }

    @Override
    public Optional<Asignacion> buscarPorDonacion(UUID idDonacion) {
        return this.realizadas.stream()
                .filter(asignacion -> asignacion.getDonacion() != null
                        && Objects.equals(asignacion.getDonacion().getId(), idDonacion))
                .findFirst();
    }

    @Override
    public List<Asignacion> buscarPorDonaciones(java.util.Collection<UUID> idsDonaciones) {
        return this.realizadas.stream()
                .filter(asignacion -> asignacion.getDonacion() != null
                        && idsDonaciones.contains(asignacion.getDonacion().getId()))
                .toList();
    }

    @Override
    public List<Asignacion> listarPorNecesidad(UUID idNecesidad) {
        return this.realizadas.stream()
                .filter(asignacion -> asignacion.getNecesidad() != null
                        && Objects.equals(asignacion.getNecesidad().getId(), idNecesidad))
                .toList();
    }

    @Override
    public int contarPorEntidadDesde(UUID idEntidad, LocalDateTime desde) {
        if (idEntidad == null) {
            return 0;
        }
        return (int) this.realizadas.stream()
                .filter(asignacion -> asignacion.getEntidad() != null
                        && idEntidad.equals(asignacion.getEntidad().getId())
                        && (desde == null || asignacion.getFecha().isAfter(desde)))
                .count();
    }
}
