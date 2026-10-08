package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;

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

    private List<OpcionEntidad> obtenerEntidadesPosibles(List<AlgoritmoAsignacion> algoritmos) {
        List<List<OpcionEntidad>> rankings = obtenerRankigsAlgoritmos(algoritmos);
        return filtrarRankings(rankings);
    }

    private List<List<OpcionEntidad>> obtenerRankigsAlgoritmos(List<AlgoritmoAsignacion> algoritmos) {
        List<List<OpcionEntidad>> rankings = new ArrayList<>();

        for (AlgoritmoAsignacion algoritmo : algoritmos) {
            List<OpcionEntidad> ranking = algoritmo.armarRanking(this.donacion, this.gestorEntidades.getEntidadesBeneficiarias());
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
                if (!contieneEntidad(rankings.get(i), opcion.getEntidad())) {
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

    private boolean contieneEntidad(List<OpcionEntidad> ranking, EntidadBeneficiaria entidad) {
        return ranking.stream().anyMatch(o -> o.getEntidad().equals(entidad));
    }

    private List<OpcionEntidad> unionRankings(List<List<OpcionEntidad>> rankings) {
        List<OpcionEntidad> union = new ArrayList<>();
        for (List<OpcionEntidad> ranking : rankings) {
            for (OpcionEntidad opcion : ranking) {
                if (!contieneEntidad(union, opcion.getEntidad())) {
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

    public void asignar(String documentoEntidad) {
        OpcionEntidad opcionElegida = this.entidades.stream()
            .filter(opcion -> opcion.getDocumentoEntidad().equals(documentoEntidad))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("La entidad no es una opción válida para esta donación."));

        Asignacion nuevaAsignacion = new Asignacion(
            this.donacion,
            opcionElegida.getEntidad(),
            opcionElegida.getNecesidad(),
            gestorAsignaciones.getNotificacionClient(),
            gestorAsignaciones.getBrokerLogisticaClient()
        );
        
        gestorAsignaciones.eliminarAsignacionesPosibles(this.id);
        gestorAsignaciones.agregarAsignacionRealizada(nuevaAsignacion);

    }
}
