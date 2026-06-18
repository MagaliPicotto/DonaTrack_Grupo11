package com.donaciones.serviciodonacionesydonantes.models.asignacionesModel;
 
import java.util.List;
 
import donaciones.DonacionIndependiente;
import personas.EntidadBeneficiaria;
 
public abstract class AlgoritmoAsignacion {
 
    /**
     * Genera un ranking de hasta 10 entidades beneficiarias candidatas
     * para recibir la donación, según el criterio propio del algoritmo.
     */
    public abstract List<EntidadBeneficiaria> armarRanking(DonacionIndependiente donacion);
}