package com.donaciones.serviciodonacionesydonantes.entidad.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;

@Service
public class GestorEntidadesBeneficiarias {
    private final List<EntidadBeneficiaria> entidadesBeneficiarias;

    public GestorEntidadesBeneficiarias() {
        this.entidadesBeneficiarias = new ArrayList<>();
    }

    public List<EntidadBeneficiaria> getEntidadesBeneficiarias() {
        return Collections.unmodifiableList(entidadesBeneficiarias);
    }

    public EntidadBeneficiaria crear(EntidadBeneficiaria entidad){ 
        String cuit = entidad.getPersonaJuridica().getDocumento().getDetalle();
        if (obtenerPorDocumento(cuit) != null) return null;

        entidadesBeneficiarias.add(entidad);
        return entidad;
    }

    public EntidadBeneficiaria obtenerPorDocumento(String documento) {
        return entidadesBeneficiarias.stream()
            .filter(e -> e.getPersonaJuridica().getDocumento().getDetalle().equals(documento))
            .findFirst()
            .orElse(null);
    }

    public EntidadBeneficiaria modificar(EntidadBeneficiaria entidadActualizada) {
        String cuit = entidadActualizada.getPersonaJuridica().getDocumento().getDetalle();
        EntidadBeneficiaria entidadExistente =  this.obtenerPorDocumento(cuit);
        int index = entidadesBeneficiarias.indexOf(entidadExistente);
        entidadesBeneficiarias.set(index, entidadActualizada);
        return entidadActualizada;
    }

    public boolean eliminar(String documento) {
        EntidadBeneficiaria entidad = obtenerPorDocumento(documento);
        if (entidad == null) return false;

        entidadesBeneficiarias.remove(entidad);
        return true;
    }

    public List<EntidadBeneficiaria> obtenerConNecesidadesInsatisfechas() {
        List<EntidadBeneficiaria> entidadesConNecesidadesInsatisfechas = new ArrayList<>();

        for (EntidadBeneficiaria entidad : entidadesBeneficiarias) {
            if (!entidad.obtenerNecesidadesInsatisfechas().isEmpty()) {
                entidadesConNecesidadesInsatisfechas.add(entidad);
            }
        }

        return entidadesConNecesidadesInsatisfechas;
    }

    public List<DonacionIndependiente> obtenerDonacionesAsignadas(String documento, List<Asignacion> asignaciones) {
        EntidadBeneficiaria entidad = obtenerPorDocumento(documento);
        if (entidad == null) {
            return null;
        }

        return asignaciones.stream()
            .filter(asignacion -> asignacion.getEntidad().equals(entidad))
            .map(Asignacion::getDonacion)
            .toList();
    }
}
