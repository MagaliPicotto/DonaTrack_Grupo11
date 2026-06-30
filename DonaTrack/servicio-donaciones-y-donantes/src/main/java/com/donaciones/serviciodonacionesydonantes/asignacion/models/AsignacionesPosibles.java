package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.services.AsignacionService;

public class AsignacionesPosibles {

    private DonacionIndependiente donacion;
    private GestorEntidadesBeneficiarias gestorEntidades;
    private List<OpcionEntidad> entidades;

    public AsignacionesPosibles(DonacionIndependiente donacion,
                                AsignacionService gestorAsignacion,
                                GestorEntidadesBeneficiarias gestorEntidades,
                                List<OpcionEntidad> entidades) {
        this.donacion = donacion;
        this.gestorEntidades = gestorEntidades;
        this.entidades = entidades;
    }

    public void obtenerEntidadesPosibles(List<AlgoritmoAsignacion> algoritmos) {
        List<List<OpcionEntidad>> rankings = obtenerRankigsAlgoritmos(algoritmos);
        this.entidades = filtrarRankings(rankings);
    }

    private List<List<OpcionEntidad>> obtenerRankigsAlgoritmos(List<AlgoritmoAsignacion> algoritmos) {
        List<List<OpcionEntidad>> rankings = new ArrayList<>();

        for (AlgoritmoAsignacion algoritmo : algoritmos) {
            List<OpcionEntidad> ranking = algoritmo.armarRanking(donacion);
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

    public DonacionIndependiente getDonacion() {
        return donacion;
    }

    public void setDonacion(DonacionIndependiente donacion) {
        this.donacion = donacion;
    }

    public GestorEntidadesBeneficiarias getGestorEntidades() {
        return gestorEntidades;
    }

    public void setGestorEntidades(GestorEntidadesBeneficiarias gestorEntidades) {
        this.gestorEntidades = gestorEntidades;
    }

    public List<OpcionEntidad> getEntidades() {
        return entidades;
    }

    public void setEntidades(List<OpcionEntidad> entidades) {
        this.entidades = entidades;
    }
}