package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public class OpcionEntidad {

    private EntidadBeneficiaria entidad;
    private Necesidad necesidad;

    public OpcionEntidad(EntidadBeneficiaria entidad, Necesidad necesidad) {
        this.entidad = entidad;
        this.necesidad = necesidad;
    }

    public EntidadBeneficiaria getEntidad() {
        return entidad;
    }

    public Necesidad getNecesidad() {
        return necesidad;
    }
}