package com.donaciones.serviciodonacionesydonantes.necesidad.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;


import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.PeriodoNecesidad;

@Service
public class GestorNecesidadService {
    private List<Necesidad> necesidades;
    //private int ultimoId;
    private GestorEntidadesBeneficiarias gestorEntidades; 

     public GestorNecesidadService() {
        this.necesidades = new ArrayList<>();
        this.gestorEntidades = new GestorEntidadesBeneficiarias();
    }

    public void crearNecesidad(String cuitEntidad, Necesidad necesidad) {
        Subcategoria subcategoria = validarSubcategoria(necesidad.getSubcategoria());
        EntidadBeneficiaria entidad = gestorEntidades.obtenerPorDocumento(cuitEntidad);             
        entidad.agregarNecesidad(necesidad);
        necesidades.add(necesidad);
    }

    public void modificarNecesidadRecurrente(int id, NecesidadRecurrente necesidadActualizada) {
        
        Necesidad necesidad = obtenerNecesidad(id);        
        if (!(necesidad instanceof NecesidadRecurrente recurrente)) {
            throw new IllegalArgumentException("La necesidad con id " + id + " no es recurrente");
        }
        
        recurrente.setDescripcion(necesidadActualizada.getDescripcion());
        
        recurrente.setPeriodoActual(necesidadActualizada.getPeriodoActual());
        recurrente.getHistorialPeriodos().add(recurrente.getPeriodoActual());        
    }

    public void modificarNecesidadExtraordinaria(int id, NecesidadExtraordinaria necesidadActualizada) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (!(necesidad instanceof NecesidadExtraordinaria extraordinaria)) {
            throw new IllegalArgumentException("La necesidad con id " + id + " no es extraordinaria");
        }

        extraordinaria.setDescripcion(necesidadActualizada.getDescripcion());
        extraordinaria.setCantidadSolicitada(necesidadActualizada.getCantidadSolicitada());
    }

    public boolean eliminarNecesidad(int id) {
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

    public Necesidad obtenerNecesidad(int id) {
        return this.necesidades.stream()
                .filter(n -> n.getId() == id)
                .findFirst()
                .orElse(null);
    }

    private Subcategoria validarSubcategoria(int idSubcategoria) {
        //BUSCA QUE EL ID DE LA CATEGORIA EXISTA DE "BASE DE DATOS" DE SUBCATEGORIAS
        return subcategorias.stream()
            .filter(s -> s.getId().equals(idSubcategoria))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Subcategoría no encontrada: " + idSubcategoria));
}

    public List<Necesidad> getNecesidades() { return new ArrayList<>(this.necesidades); }
    public void setNecesidades(List<Necesidad> necesidades) { this.necesidades = necesidades;}
}
