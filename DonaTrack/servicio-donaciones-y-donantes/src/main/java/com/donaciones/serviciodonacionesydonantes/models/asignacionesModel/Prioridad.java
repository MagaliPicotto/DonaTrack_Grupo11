package com.donaciones.serviciodonacionesydonantes.models.asignacionesModel;
 
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.entidadModel.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.Necesidad;

 
public class Prioridad extends AlgoritmoAsignacion {
    private DonacionIndependiente donacion;
    private Necesidad necesidad;
 
    public Prioridad() {
    }
 
    public Prioridad(DonacionIndependiente donacion, Necesidad necesidad) {
        this.donacion = donacion;
        this.necesidad = necesidad;
    }

    public DonacionIndependiente getDonacion() { 
        return donacion; 
    }
    
    public void setDonacion(DonacionIndependiente donacion) { 
        this.donacion = donacion; }
    
    public Necesidad getNecesidad() { 
        return necesidad; 
    }

    public void setNecesidad(Necesidad necesidad) { 
        this.necesidad = necesidad; 
    }
 
    /**
     * Asigna prioridad a organizaciones que hayan recibido menos
     * donaciones en el último trimestre.
     */
    @Override
    public List<EntidadBeneficiaria> armarRanking(DonacionIndependiente donacion) {
        List<EntidadBeneficiaria> ranking = new ArrayList<>();
        // Lógica de priorización según historial de donaciones recibidas
        // en el último trimestre. Se devuelven hasta 10 candidatas.
        return ranking;
    }
}