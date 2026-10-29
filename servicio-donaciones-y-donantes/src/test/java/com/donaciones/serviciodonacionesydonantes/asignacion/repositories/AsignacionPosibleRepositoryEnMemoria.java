package com.donaciones.serviciodonacionesydonantes.asignacion.repositories;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;

/** Doble en memoria para los tests que no levantan Postgres. */
public class AsignacionPosibleRepositoryEnMemoria implements AsignacionPosibleRepository {

    private final List<AsignacionPosible> posibles = new ArrayList<>();

    @Override
    public AsignacionPosible guardar(AsignacionPosible posible) {
        this.posibles.add(posible);
        return posible;
    }

    @Override
    public List<AsignacionPosible> listarPorDonacion(UUID idDonacion) {
        return this.posibles.stream()
                .filter(posible -> mismoId(posible.getDonacion() == null ? null : posible.getDonacion().getId(), idDonacion))
                .toList();
    }

    @Override
    public boolean hayPorDonacion(UUID idDonacion) {
        return !listarPorDonacion(idDonacion).isEmpty();
    }

    @Override
    public void eliminarPorDonacion(UUID idDonacion) {
        this.posibles.removeIf(posible -> mismoId(
                posible.getDonacion() == null ? null : posible.getDonacion().getId(), idDonacion));
    }

    private boolean mismoId(UUID actual, UUID esperado) {
        return Objects.equals(actual, esperado);
    }
}
