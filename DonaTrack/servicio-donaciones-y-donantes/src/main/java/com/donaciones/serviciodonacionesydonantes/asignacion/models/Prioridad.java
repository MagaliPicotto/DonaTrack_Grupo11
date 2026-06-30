package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.AsignacionService;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public class Prioridad extends AlgoritmoAsignacion {
    private static final int mesesTrimestre = 3;
    private DonacionIndependiente donacion;
    private AsignacionService gestorAsignacion;


    public Prioridad(DonacionIndependiente donacion , AsignacionService gestorAsignacion) {
        this.donacion = donacion;
        this.gestorAsignacion = gestorAsignacion;
    }

    public DonacionIndependiente getDonacion() { 
        return donacion; 
    }
    
    public void setDonacion(DonacionIndependiente donacion) { 
        this.donacion = donacion; 
    }

    @Override
    public List<OpcionEntidad> armarRanking(DonacionIndependiente donacion, List<EntidadBeneficiaria> entidades) {
        List<OpcionEntidad> ranking = filtrarEntidades(entidades);

        ranking.sort((o1, o2) -> {
            EntidadBeneficiaria entidad1 = o1.getEntidad();
            EntidadBeneficiaria entidad2 = o2.getEntidad();
            int cantDonaciones = gestorAsignacion.obtenerCantDonaciones(entidad1);
            int cantDonaciones2 = gestorAsignacion.obtenerCantDonaciones(entidad2);

            return Integer.compare(cantDonaciones, cantDonaciones2);
        });
        
        return ranking;
    }

    @Override
    protected List<OpcionEntidad> filtrarEntidades(List<EntidadBeneficiaria> entidades) {
        String nombreSubcategoriaDonacion = this.donacion.getCriterio().getSubcategoria().getNombre();
        List<OpcionEntidad> opciones = new ArrayList<>();

        for (EntidadBeneficiaria entidad : entidades) {
            for (Necesidad n : entidad.getNecesidades()) {
                if (nombreSubcategoriaDonacion.equals(n.getSubcategoria().getNombre())) {
                    opciones.add(new OpcionEntidad(entidad, n));
                    break;
                }
            }
        }
        return opciones;
    }
}