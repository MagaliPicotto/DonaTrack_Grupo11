package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.time.LocalDateTime;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.Necesidad;

public class Asignacion {
    private DonacionIndependiente donacion;
    private EntidadBeneficiaria entidad;
    private LocalDateTime fecha;
    private Necesidad necesidad;
 
    public Asignacion(DonacionIndependiente donacion, EntidadBeneficiaria entidad, LocalDateTime fecha, Necesidad necesidad) {
        this.donacion = donacion;
        this.entidad = entidad;
        this.fecha = fecha;
        this.necesidad = necesidad;
    }

    public DonacionIndependiente getDonacion() {
        return donacion; 
    }

    public void setDonacion(DonacionIndependiente donacion) {
        this.donacion = donacion; 
    }

    public EntidadBeneficiaria getEntidad() {
        return entidad; 
    }

    public void setEntidad(EntidadBeneficiaria entidad) { 
        this.entidad = entidad; 
    }

    public LocalDateTime getFecha() { 
        return fecha; 
    }

    public void setFecha(LocalDateTime fecha) { 
        this.fecha = fecha; 
    }

    public Necesidad getNecesidad(){
        return this.necesidad;
    }

    public void setNecesidad (Necesidad necesidad){
        this.necesidad = necesidad;
    }
}