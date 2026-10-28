package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;

public class NecesidadExtraordinaria extends Necesidad {
    private List<DonacionIndependiente> segmentos;
    private String situacion;
    private float cantidadSolicitada;

    public NecesidadExtraordinaria(UUID id, Subcategoria subcategoria, String descripcion, float cantidadSolicitada,
        List<DonacionIndependiente> segmentos, String situacion) {
        super(id, subcategoria, descripcion, EstadoNecesidad.PENDIENTE);
        this.segmentos = segmentos != null ? segmentos : new ArrayList<>();
        this.situacion = situacion;
        setCantidadSolicitada(cantidadSolicitada);
    }


    @Override
    public boolean estaSatisfecha() {
        return getCantidadCubierta() >= this.cantidadSolicitada;
    }

    @Override
    public float getCantidadCubierta() {
        return (float) this.segmentos.stream().mapToDouble(DonacionIndependiente::cantidadTotal).sum();
    }

    @Override
    public float getCantidadSolicitada() {
        return this.cantidadSolicitada;
    }

    public void setCantidadSolicitada(float cantidadSolicitada) {
        validarCantidad(cantidadSolicitada);
        this.cantidadSolicitada = cantidadSolicitada;
    }

    @Override
    public void asignarSegmento(DonacionIndependiente segmento) {
        this.segmentos.add(segmento);
        if (estaSatisfecha()) {
            this.estadoNecesidad = EstadoNecesidad.SATISFECHA;
    }
}

    public List<DonacionIndependiente> getSegmentos() {
        return this.segmentos;
    }

    public void setSegmentos(List<DonacionIndependiente> segmentos) {
        this.segmentos = segmentos;
    }

    public String getSituacion() {
        return this.situacion;
    }

    public void setSituacion(String situacion) {
        this.situacion = situacion;
    }
}
