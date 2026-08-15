package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
public class OpcionEntidad {
    private final EntidadBeneficiaria entidad;
    private final Necesidad necesidad;

    public OpcionEntidad(EntidadBeneficiaria entidad, Necesidad necesidad) {
        this.entidad = entidad;
        this.necesidad = necesidad;
    }

    public EntidadBeneficiaria getEntidad() {
        return this.entidad;
    }

    public Necesidad getNecesidad() {
        return this.necesidad;
    }

    public String getDocumentoEntidad() {
        return this.entidad.getPersonaJuridica().getDocumento().getDetalle();
    }
}