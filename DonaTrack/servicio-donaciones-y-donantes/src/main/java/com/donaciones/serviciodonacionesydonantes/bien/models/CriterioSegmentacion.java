package com.donaciones.serviciodonacionesydonantes.bien.models;

import java.time.LocalDate;
import java.util.Objects;

public class CriterioSegmentacion{

    private Subcategoria subcategoria;
    private LocalDate fechaVencimiento;
    private Boolean usado;

    public CriterioSegmentacion(Subcategoria subcategoria, LocalDate fechaVencimiento, Boolean usado){
    this.subcategoria = subcategoria;
    this.fechaVencimiento = fechaVencimiento;
    this.usado = usado;
    }

    public Subcategoria getSubcategoria(){
    return subcategoria;
    }

    public void setSubcategoria(Subcategoria subcategoria){
    this.subcategoria = subcategoria;
    }

    public LocalDate getFechaVencimiento(){
    return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento){
    this.fechaVencimiento = fechaVencimiento;
    }

    public Boolean getUsado(){
    return usado;
    }

    public void setUsado(Boolean usado){
    this.usado = usado;
    }

    public boolean coincideCon(CriterioSegmentacion otro) {
        if (otro == null) return false;
        return Objects.equals(this.subcategoria, otro.subcategoria)
            && Objects.equals(this.fechaVencimiento, otro.fechaVencimiento)
            && Objects.equals(this.usado, otro.usado);
    }
}