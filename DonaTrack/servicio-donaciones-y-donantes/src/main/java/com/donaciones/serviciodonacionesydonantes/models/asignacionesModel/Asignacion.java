package com.donaciones.serviciodonacionesydonantes.models.asignacionesModel;

import java.time.LocalDateTime;
 
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.entidadModel.EntidadBeneficiaria;

 
public class Asignacion {
    private DonacionIndependiente donacion;
    private EntidadBeneficiaria entidad;
    private LocalDateTime fecha;
 
    public Asignacion(DonacionIndependiente donacion, EntidadBeneficiaria entidad, LocalDateTime fecha) {
        this.donacion = donacion;
        this.entidad = entidad;
        this.fecha = fecha;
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
}