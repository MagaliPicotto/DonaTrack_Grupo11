package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;

public class AsignacionesPosibles {
    private final int id;
    private DonacionIndependiente donacion;
    private GestorEntidadesBeneficiarias gestorEntidades;
    private List<OpcionEntidad> entidades;

    public AsignacionesPosibles(DonacionIndependiente donacion, List<AlgoritmoAsignacion> algoritmos, int id) {
        this.id = id;
        this.donacion = donacion;
        this.gestorEntidades = new GestorEntidadesBeneficiarias();
        this.entidades = obtenerEntidadesPosibles(algoritmos);
    }

    public int getId() {
        return id;
    }

    public DonacionIndependiente getDonacionIndependiente() {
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

    public DonacionIndependiente getDonacion() {
        return donacion;
    }

    public void setDonacion(DonacionIndependiente donacion) {
        this.donacion = donacion;
    }

    public List<OpcionEntidad> getEntidades() {
        return entidades;
    }

    public void setEntidades(List<OpcionEntidad> entidades) {
        this.entidades = entidades;
    }
}