package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.bien.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;

public class NecesidadExtraordinaria extends Necesidad {
    private String situacion;
    private float cantidadSolicitada;
    private List<Asignacion> asignaciones;

    public NecesidadExtraordinaria(int id, Subcategoria subcategoria, String descripcion, float cantidadSolicitada,
        List<Asignacion> asignaciones, String situacion) {
        super(id, subcategoria, descripcion);
        this.situacion = situacion;
        this.cantidadSolicitada = cantidadSolicitada;
        this.asignaciones = asignaciones != null ? asignaciones : new ArrayList<>();
    }

    @Override
    public boolean estaSatisfecha() {
        return cantidadCubierta() >= this.cantidadSolicitada;
    }

    @Override
    public float cantidadCubierta() {
        return (float) this.asignaciones.stream()
            .map(Asignacion::getDonacion)
            .filter(java.util.Objects::nonNull)
            .mapToDouble(DonacionIndependiente::cantidadTotal)
            .sum();
    }

    @Override
    public float getCantidadSolicitada() {
        return this.cantidadSolicitada;
    }

    public void setCantidadSolicitada(float cantidadSolicitada) {
        this.cantidadSolicitada = cantidadSolicitada;
        actualizarEstado();
    }

    public void agregarAsignacion(Asignacion asignacion) {
        if (asignacion != null) {
            this.asignaciones.add(asignacion);
            actualizarEstado();
        }
    }

    @Override
    public void asignarSegmento(DonacionIndependiente segmento) {
        if (segmento == null) {
            return;
        }
        agregarAsignacion(new Asignacion(segmento, null, this));
    }

    public List<Asignacion> getAsignaciones() {
        return this.asignaciones;
    }

    public void setAsignaciones(List<Asignacion> asignaciones) {
        this.asignaciones = asignaciones != null ? asignaciones : new ArrayList<>();
        actualizarEstado();
    }

    public String getSituacion() {
        return this.situacion;
    }

    public void setSituacion(String situacion) {
        this.situacion = situacion;
    }
}
