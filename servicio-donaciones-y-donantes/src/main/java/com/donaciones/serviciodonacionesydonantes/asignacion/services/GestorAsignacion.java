package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Prioridad;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.plugins.BrokerLogisticaClient;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;

@Service
public class GestorAsignacion {
    private final GestorEntidadesBeneficiarias gestorEntidades;
    private final GestorDonaciones gestorDonaciones;
    private final NotificacionClient notificacionClient;
    private final BrokerLogisticaClient brokerLogisticaClient;
    private final List<AsignacionesPosibles> asignacionesPosibles;
    private final List<Asignacion> asignacionesRealizadas;
    private final List<AlgoritmoAsignacion> algoritmos;

    public GestorAsignacion(
        GestorEntidadesBeneficiarias gestorEntidades,
        GestorDonaciones gestorDonaciones,
        NotificacionClient notificacionClient,
        BrokerLogisticaClient brokerLogisticaClient
    ) {
        this.gestorEntidades = gestorEntidades;
        this.gestorDonaciones = gestorDonaciones;
        this.notificacionClient = notificacionClient;
        this.brokerLogisticaClient = brokerLogisticaClient;
        this.asignacionesPosibles = new ArrayList<>();
        this.asignacionesRealizadas = new ArrayList<>();
        this.algoritmos = new ArrayList<>();
        this.algoritmos.add(new Prioridad(this));
        this.algoritmos.add(new CompatibilidadSemantica());
    }

    public GestorEntidadesBeneficiarias getGestorEntidades() {
        return this.gestorEntidades;
    }

    public NotificacionClient getNotificacionClient() {
        return this.notificacionClient;
    }

    public BrokerLogisticaClient getBrokerLogisticaClient() {
        return this.brokerLogisticaClient;
    }

    public AsignacionesPosibles generarAsignacionesPosibles(DonacionIndependiente donacion) {
        return new AsignacionesPosibles(donacion, this);
    }

    // getters
    public List<AsignacionesPosibles> getAsignacionesPosibles() {
        return this.asignacionesPosibles;
    }

    public List<Asignacion> getAsignacionesRealizadas() {
        return this.asignacionesRealizadas;
    }

    public List<AlgoritmoAsignacion> getAlgoritmosAsignacion() {
        return this.algoritmos;
    }

    public void agregarAsignacionesPosibles(AsignacionesPosibles nuevasAsignaciones) {
        this.asignacionesPosibles.add(nuevasAsignaciones);
    }

    public void eliminarAsignacionesPosibles(int idAsignacion) {
        this.asignacionesPosibles.removeIf(a -> a.getId() == idAsignacion);
    }

    public void agregarAsignacionRealizada(Asignacion nuevaAsignacion) {
        this.asignacionesRealizadas.add(nuevaAsignacion);
        if (nuevaAsignacion.getDonacion() != null) {
            this.gestorDonaciones.guardar(nuevaAsignacion.getDonacion());
        }
    }

    public AsignacionesPosibles obtenerAsignacionesPosiblesDonacion(UUID idDonacion) {
        return this.asignacionesPosibles.stream()
            .filter(a -> Objects.equals(a.getDonacion().getId(), idDonacion))
            .findFirst()
            .orElse(null);
    }

    public void agregarAlgoritmo(AlgoritmoAsignacion algoritmo) {
        this.algoritmos.add(algoritmo);
    }

    public Optional<Asignacion> buscarAsignacionPorDonacion(UUID idDonacion) {
        return this.asignacionesRealizadas.stream()
            .filter(asignacion -> Objects.equals(asignacion.getDonacion().getId(), idDonacion))
            .findFirst();
    }

    public float cantidadAsignada(Necesidad necesidad, LocalDate desde, LocalDate hasta) {
        return (float) asignacionesRealizadas.stream()
            .filter(asignacion -> Objects.equals(asignacion.getNecesidad().getId(), necesidad.getId()))
            .filter(asignacion -> {
                LocalDate fecha = asignacion.getFecha().toLocalDate();
                return (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta));
            })
            .mapToDouble(asignacion -> asignacion.getDonacion().cantidadTotal())
            .sum();
    }

    public int obtenerCantAsignaciones(EntidadBeneficiaria entidad, Integer mesesAtras) {
        final LocalDateTime fechaLimite = mesesAtras != null ?
            LocalDateTime.now().minusMonths(mesesAtras) : null;

        return (int) asignacionesRealizadas.stream()
            .filter(asignacion -> asignacion.getEntidad().equals(entidad) &&
                    (fechaLimite == null || asignacion.getFecha().isAfter(fechaLimite)))
            .count();
    }
}
