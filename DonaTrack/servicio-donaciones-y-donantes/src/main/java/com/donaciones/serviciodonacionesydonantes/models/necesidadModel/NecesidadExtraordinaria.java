package com.donaciones.serviciodonacionesydonantes.models.necesidadModel;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.categoriaModel.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;


public class NecesidadExtraordinaria extends Necesidad {
    private List<DonacionIndependiente> segmentos;
    private String situacion;
    private float cantidadSolicitada;

    public NecesidadExtraordinaria(int id, Subcategoria subcategoria, String descripcion, float cantidadSolicitada,
        List<DonacionIndependiente> segmentos, String situacion) {
        super(id, subcategoria, descripcion);
        this.segmentos = segmentos != null ? segmentos : new ArrayList<>();
        this.situacion = situacion;
        this.cantidadSolicitada = cantidadSolicitada;
    }

    @Override
    public boolean satisfecha() {
        return cantidadCubierta() >= this.cantidadSolicitada;
    }

    @Override
    public float cantidadCubierta() {
        return (float) this.segmentos.stream().mapToDouble(DonacionIndependiente::cantidadTotal).sum();
    }

    @Override
    public float getCantidadSolicitada() {
        return this.cantidadSolicitada;
    }

    @Override
    public void asignarSegmento(DonacionIndependiente segmento) {
        this.segmentos.add(segmento);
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

    public void setCantidadSolicitada(float cantidadSolicitada) {
        this.cantidadSolicitada = cantidadSolicitada;
    }
}
