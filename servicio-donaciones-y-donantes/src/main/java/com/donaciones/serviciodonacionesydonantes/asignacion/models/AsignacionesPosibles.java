package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;

public class AsignacionesPosibles {
    private final int id;
    private DonacionIndependiente donacion;
    private GestorEntidadesBeneficiarias gestorEntidades;
    private List<OpcionEntidad> entidades;

    public AsignacionesPosibles(
        DonacionIndependiente donacion,
        List<AlgoritmoAsignacion> algoritmos,
        GestorEntidadesBeneficiarias gestorEntidades,
        int id
    ) {
        this.id = id;
        this.donacion = donacion;
        this.gestorEntidades = gestorEntidades;
        this.entidades = obtenerEntidadesPosibles(algoritmos);
    }

    public int getId() {
        return id;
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

    public List<OpcionEntidad> obtenerEntidadesPosibles(List<AlgoritmoAsignacion> algoritmos) {
        List<List<OpcionEntidad>> rankings = obtenerRankingsAlgoritmos(algoritmos);
        return filtrarRankings(rankings);
    }

    public List<List<OpcionEntidad>> obtenerRankingsAlgoritmos(List<AlgoritmoAsignacion> algoritmos) {
        List<List<OpcionEntidad>> rankings = new ArrayList<>();

        for (AlgoritmoAsignacion algoritmo : algoritmos) {
            List<OpcionEntidad> ranking = algoritmo.armarRanking(
                this.donacion,
                this.gestorEntidades.getEntidadesBeneficiarias()
            );
            rankings.add(ranking);
        }

        return rankings;
    }

    public List<OpcionEntidad> filtrarRankings(List<List<OpcionEntidad>> rankings) {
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
            return unionRanking(rankings);
        }

        return coincidencias;
    }

    public boolean contieneEntidad(List<OpcionEntidad> ranking, EntidadBeneficiaria entidad) {
        return ranking.stream().anyMatch(o -> o.getEntidad().equals(entidad));
    }

    public List<OpcionEntidad> unionRanking(List<List<OpcionEntidad>> rankings) {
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
}
