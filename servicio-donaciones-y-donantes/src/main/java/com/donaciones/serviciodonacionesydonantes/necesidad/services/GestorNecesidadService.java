package com.donaciones.serviciodonacionesydonantes.necesidad.services;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;

@Service
public class GestorNecesidadService {
    private List<Necesidad> necesidades;
    //private int ultimoId;
    private GestorEntidadesBeneficiarias gestorEntidades; 

     public GestorNecesidadService(GestorEntidadesBeneficiarias gestorEntidades) {
        this.necesidades = new ArrayList<>();
        this.gestorEntidades = gestorEntidades;
    }

    public Necesidad crearNecesidad(String cuitEntidad, Necesidad necesidad) {
        if (obtenerNecesidad(necesidad.getId()) != null) return null;

        EntidadBeneficiaria entidad = gestorEntidades.obtenerPorDocumento(cuitEntidad);
        entidad.agregarNecesidad(necesidad);
        necesidades.add(necesidad);

        return necesidad;
    }

    public void modificarNecesidadRecurrente(UUID id, NecesidadRecurrente necesidadActualizada) {
        
        Necesidad necesidad = obtenerNecesidad(id);        
        if (!(necesidad instanceof NecesidadRecurrente recurrente)) {
            throw new IllegalArgumentException("La necesidad con id " + id + " no es recurrente");
        }
        
        recurrente.setDescripcion(necesidadActualizada.getDescripcion());
        
        recurrente.setPeriodoActual(necesidadActualizada.getPeriodoActual());
        recurrente.getHistorialPeriodos().add(recurrente.getPeriodoActual());        
    }

    public void modificarNecesidadExtraordinaria(UUID id, NecesidadExtraordinaria necesidadActualizada) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (!(necesidad instanceof NecesidadExtraordinaria extraordinaria)) {
            throw new IllegalArgumentException("La necesidad con id " + id + " no es extraordinaria");
        }

        extraordinaria.setDescripcion(necesidadActualizada.getDescripcion());
        extraordinaria.setCantidadSolicitada(necesidadActualizada.getCantidadSolicitada());
    }

    public boolean eliminarNecesidad(UUID id) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (necesidad == null) return false;
        
        this.necesidades.remove(necesidad);
        
        for (EntidadBeneficiaria entidad : this.gestorEntidades.getEntidadesBeneficiarias()) {
            if (entidad.getNecesidades() != null && entidad.getNecesidades().contains(necesidad)) {
                entidad.getNecesidades().remove(necesidad);
                break;
            }
        }
        return true;
    }

    public Necesidad obtenerNecesidad(UUID id) {
        return this.necesidades.stream()
                .filter(n -> n.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public List<Necesidad> getNecesidades() { return new ArrayList<>(this.necesidades); }
    public void setNecesidades(List<Necesidad> necesidades) { this.necesidades = necesidades;}
}
