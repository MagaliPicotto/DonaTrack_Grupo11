package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public class AsignacionesPosibles {
    private final int id;
    private final DonacionIndependiente donacion;
    private final List<OpcionEntidad> entidades;
    private final GestorAsignacion gestorAsignaciones;
    private final GestorEntidadesBeneficiarias gestorEntidades;

    public AsignacionesPosibles(DonacionIndependiente donacion, GestorAsignacion gestorAsignacion) {
        this.donacion = donacion;
        this.gestorAsignaciones = gestorAsignacion;
        this.gestorEntidades = gestorAsignacion.getGestorEntidades();

        List<AlgoritmoAsignacion> algoritmos = gestorAsignaciones.getAlgoritmosAsignacion();
        int idGenerado = gestorAsignaciones.getAsignacionesPosibles().size() + 1;

        this.id = idGenerado;
        this.entidades = obtenerEntidadesPosibles(algoritmos);
        cargarPosibilidadesObtenidas();
    }

    // Getters

    public int getId() {
        return id;
    }

    public DonacionIndependiente getDonacion() {
        return this.donacion;
    }

    public List<OpcionEntidad> getOpcionesEntidades() {
        return this.entidades;
    }

    // Primero se ofrecen las necesidades pendientes; solo si no hay ninguna opción se suman las satisfechas.
    private List<OpcionEntidad> obtenerEntidadesPosibles(List<AlgoritmoAsignacion> algoritmos) {
        List<OpcionEntidad> opciones = filtrarRankings(obtenerRankingsAlgoritmos(algoritmos, false));
        if (opciones.isEmpty()) {
            opciones = filtrarRankings(obtenerRankingsAlgoritmos(algoritmos, true));
        }
        return opciones;
    }

    private List<List<OpcionEntidad>> obtenerRankingsAlgoritmos(List<AlgoritmoAsignacion> algoritmos, boolean incluirSatisfechas) {
        List<List<OpcionEntidad>> rankings = new ArrayList<>();

        for (AlgoritmoAsignacion algoritmo : algoritmos) {
            List<OpcionEntidad> ranking = algoritmo.armarRanking(
                this.donacion,
                this.gestorEntidades.getEntidadesBeneficiarias(),
                incluirSatisfechas
            );
            rankings.add(ranking);
        }

        return rankings;
    }

    private List<OpcionEntidad> filtrarRankings(List<List<OpcionEntidad>> rankings) {
        if (rankings.isEmpty()) {
            return new ArrayList<>();
        }

        List<OpcionEntidad> coincidencias = new ArrayList<>();
        for (OpcionEntidad opcion : rankings.get(0)) {
            boolean estaEnTodos = true;
            for (int i = 1; i < rankings.size(); i++) {
                if (!contieneNecesidad(rankings.get(i), opcion.getNecesidad())) {
                    estaEnTodos = false;
                    break;
                }
            }
            if (estaEnTodos) {
                coincidencias.add(opcion);
            }
        }

        if (coincidencias.isEmpty()) {
            return unionRankings(rankings);
        }

        return coincidencias;
    }

    // Las opciones se comparan por necesidad: una misma entidad puede tener varias.
    private boolean contieneNecesidad(List<OpcionEntidad> ranking, Necesidad necesidad) {
        return ranking.stream().anyMatch(o -> Objects.equals(o.getNecesidad().getId(), necesidad.getId()));
    }

    private List<OpcionEntidad> unionRankings(List<List<OpcionEntidad>> rankings) {
        List<OpcionEntidad> union = new ArrayList<>();
        for (List<OpcionEntidad> ranking : rankings) {
            for (OpcionEntidad opcion : ranking) {
                if (!contieneNecesidad(union, opcion.getNecesidad())) {
                    union.add(opcion);
                }
            }
        }
        return union;
    }

    public OpcionEntidad obtenerOpcionEntidad(int index) {
        return this.entidades.get(index);
    }

    private void cargarPosibilidadesObtenidas() {
        gestorAsignaciones.agregarAsignacionesPosibles(this);
    }

    public void asignar(UUID idNecesidad) {
        OpcionEntidad opcionElegida = this.entidades.stream()
            .filter(opcion -> Objects.equals(opcion.getNecesidad().getId(), idNecesidad))
            .findFirst()
            .orElseThrow(() -> new SolicitudInvalidaException(
                "La necesidad " + idNecesidad + " no es una opción válida para esta donación."));

        Necesidad necesidad = opcionElegida.getNecesidad();
        if (!necesidad.esElegible(LocalDate.now())) {
            String motivo = necesidad.isActiva() ? "no tiene un período vigente" : "está inactiva";
            throw new ConflictoException("La necesidad " + idNecesidad + " ya no puede recibir donaciones: " + motivo + ".");
        }

        Asignacion nuevaAsignacion = new Asignacion(
            this.donacion,
            opcionElegida.getEntidad(),
            necesidad,
            gestorAsignaciones.getNotificacionClient(),
            gestorAsignaciones.getBrokerLogisticaClient()
        );

        gestorAsignaciones.eliminarAsignacionesPosibles(this.id);
        gestorAsignaciones.agregarAsignacionRealizada(nuevaAsignacion);
    }
}
