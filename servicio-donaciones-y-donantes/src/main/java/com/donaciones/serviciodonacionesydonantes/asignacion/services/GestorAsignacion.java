package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionPosibleRepository;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

@Service
public class GestorAsignacion {

    private final AsignacionPosibleRepository posibles;
    private final AsignacionRepository realizadas;

    public GestorAsignacion(AsignacionPosibleRepository posibles, AsignacionRepository realizadas) {
        this.posibles = posibles;
        this.realizadas = realizadas;
    }

    public AsignacionPosible guardarPosible(AsignacionPosible posible) {
        return this.posibles.guardar(posible);
    }

    public List<AsignacionPosible> listarPosibles(UUID idDonacion) {
        return this.posibles.listarPorDonacion(idDonacion);
    }

    public boolean hayPosibles(UUID idDonacion) {
        return this.posibles.hayPorDonacion(idDonacion);
    }

    public void eliminarPosibles(UUID idDonacion) {
        this.posibles.eliminarPorDonacion(idDonacion);
    }

    public Asignacion guardarRealizada(Asignacion asignacion) {
        return this.realizadas.guardar(asignacion);
    }

    public List<Asignacion> listarRealizadas() {
        return this.realizadas.listar();
    }

    public Optional<Asignacion> buscarRealizada(UUID idDonacion) {
        return this.realizadas.buscarPorDonacion(idDonacion);
    }

    /** Suma lo asignado a esta necesidad. desde/hasta (inclusivos) pueden ser null para no acotar. */
    public float cantidadAsignada(Necesidad necesidad, LocalDate desde, LocalDate hasta) {
        if (necesidad == null || necesidad.getId() == null) {
            return 0f;
        }
        return (float) this.realizadas.listarPorNecesidad(necesidad.getId()).stream()
                .filter(asignacion -> {
                    LocalDate fecha = asignacion.getFecha().toLocalDate();
                    return (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta));
                })
                .mapToDouble(asignacion -> asignacion.getDonacion().cantidadTotal())
                .sum();
    }

    public int obtenerCantAsignaciones(EntidadBeneficiaria entidad, Integer mesesAtras) {
        if (entidad == null || entidad.getId() == null) {
            return 0;
        }
        final LocalDateTime fechaLimite = mesesAtras != null
                ? LocalDateTime.now().minusMonths(mesesAtras) : null;

        return this.realizadas.contarPorEntidadDesde(entidad.getId(), fechaLimite);
    }
}
