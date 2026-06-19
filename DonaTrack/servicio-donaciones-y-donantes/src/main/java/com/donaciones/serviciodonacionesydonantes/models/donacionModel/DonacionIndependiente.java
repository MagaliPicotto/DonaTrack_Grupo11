package com.donaciones.serviciodonacionesydonantes.models.donacionModel;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.bienModel.Bien;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.Necesidad;

import com.donaciones.serviciodonacionesydonantes.models.enums.EstadoSegmento;



public class DonacionIndependiente {
    private List<Bien> bienes;
    private Donacion donacion;
    private CriterioSegmentacion criterio;
    private Necesidad necesidad;
    private LocalDate fechaAsignacion;
    private EstadoSegmento estadoSegmento;
    private LocalDate fechaUltimaModificacion;
    private String usuarioUltimaModificacion;

    public DonacionIndependiente(List<Bien> bienes, Donacion donacion, CriterioSegmentacion criterio, Necesidad necesidad, LocalDate fechaAsignacion, EstadoSegmento estadoSegmento) {
        this.bienes = bienes != null ? bienes : new ArrayList<>();
        this.donacion = donacion;
        this.criterio = criterio;
        this.necesidad = necesidad;
        this.fechaAsignacion = fechaAsignacion;
        this.estadoSegmento = estadoSegmento != null ? estadoSegmento : EstadoSegmento.EN_DEPOSITO;
    }

    public List<Bien> getBienes() {
        return this.bienes;
    }

    public void setBienes(List<Bien> bienes) {
        this.bienes = bienes;
    }

    public Donacion getDonacion() {
        return this.donacion;
    }

    public void setDonacion(Donacion donacion) {
        this.donacion = donacion;
    }

    public CriterioSegmentacion getCriterio() {
        return this.criterio;
    }

    public void setCriterio(CriterioSegmentacion criterio) {
        this.criterio = criterio;
    }

    public Necesidad getNecesidad() {
        return this.necesidad;
    }

    public void setNecesidad(Necesidad necesidad) {
        this.necesidad = necesidad;
    }

    public LocalDate getFechaAsignacion() {
        return this.fechaAsignacion;
    }

    public void setFechaAsignacion(LocalDate fechaAsignacion) {
        this.fechaAsignacion = fechaAsignacion;
    }

    public EstadoSegmento getEstado() {
        return this.estadoSegmento;
    }

    public void setEstado(EstadoSegmento estadoSegmento) {
        this.estadoSegmento = estadoSegmento;
    }




    
    public float cantidadTotal() {
        return (float) bienes.stream().mapToDouble(bien -> bien.getCantidad()).sum();
    }

    public boolean asignado() {
        return this.estadoSegmento == EstadoSegmento.ASIGNADO;
    }

    public void asignar(Necesidad necesidad) {
        this.necesidad = necesidad;
        this.fechaAsignacion = LocalDate.now();
        this.estadoSegmento = EstadoSegmento.ASIGNADO;
    }
}
