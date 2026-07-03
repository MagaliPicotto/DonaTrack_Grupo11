package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;


public abstract class AlgoritmoAsignacion {
    /*
        Genera un ranking de hasta 10 entidades beneficiarias candidatas
        para recibir la donación, según el criterio propio del algoritmo.
     */
    public abstract List<OpcionEntidad> armarRanking(DonacionIndependiente donacion, List<EntidadBeneficiaria> entidades);
    protected abstract List<OpcionEntidad> filtrarEntidades(DonacionIndependiente donacion, List<EntidadBeneficiaria> entidades);
}