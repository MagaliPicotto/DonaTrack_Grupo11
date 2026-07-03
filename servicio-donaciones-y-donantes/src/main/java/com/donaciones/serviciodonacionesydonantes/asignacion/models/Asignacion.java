package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.time.LocalDateTime;

import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public class Asignacion {
    private DonacionIndependiente donacion;
    private EntidadBeneficiaria entidad;
    private Necesidad necesidad;
    private LocalDateTime fecha;

    public Asignacion(DonacionIndependiente donacion, EntidadBeneficiaria entidad, Necesidad necesidad) {
        this.donacion = donacion;
        this.entidad = entidad;
        this.necesidad = necesidad;
        this.fecha = LocalDateTime.now();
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

    public Necesidad getNecesidad() {
        return this.necesidad;
    }

    public void setNecesidad(Necesidad necesidad) {
        this.necesidad = necesidad;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }
}
