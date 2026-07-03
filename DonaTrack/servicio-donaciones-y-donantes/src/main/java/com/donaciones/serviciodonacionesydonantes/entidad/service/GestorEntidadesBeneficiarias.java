package com.donaciones.serviciodonacionesydonantes.entidad.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoJuridico;

@Service
public class GestorEntidadesBeneficiarias {
    private final List<EntidadBeneficiaria> entidadesBeneficiarias;

    public GestorEntidadesBeneficiarias() {
        this.entidadesBeneficiarias = new ArrayList<>();
    }

    public List<EntidadBeneficiaria> getEntidadesBeneficiarias() {
        return Collections.unmodifiableList(entidadesBeneficiarias);
    }

    public EntidadBeneficiaria crear(EntidadBeneficiariaDto dto) {
        Direccion direccion = new Direccion(dto.getDireccion());
        
        Documento documento = new Documento(
            TipoDocumento.valueOf(dto.getTipoDocumento().toUpperCase()),
            dto.getDetalleDocumento()
        );

        PersonaJuridica personaJuridica = new PersonaJuridica(
            new ArrayList<>(),
            direccion,
            documento,
            dto.getRazonSocial(),
            new ArrayList<>(),
            TipoJuridico.valueOf(dto.getTipo().toUpperCase()),
            dto.getRubro()
        );

        EntidadBeneficiaria entidad = new EntidadBeneficiaria(personaJuridica, null);

        entidadesBeneficiarias.add(entidad);
        return entidad;
    }

    public EntidadBeneficiaria obtenerPorDocumento(String documento) {
        return entidadesBeneficiarias.stream()
            .filter(e -> e.getPersonaJuridica().getDocumento().getDetalle().equals(documento))
            .findFirst()
            .orElse(null);
    }

    public EntidadBeneficiaria modificar(String documento, EntidadBeneficiariaDto dto) {
        EntidadBeneficiaria entidad = obtenerPorDocumento(documento);
        if (entidad == null) return null;

        PersonaJuridica personaJuridica = entidad.getPersonaJuridica();
        personaJuridica.setRazonSocial(dto.getRazonSocial());
        personaJuridica.setTipo(TipoJuridico.valueOf(dto.getTipo().toUpperCase()));
        personaJuridica.setRubro(dto.getRubro());
        personaJuridica.getDocumento().setTipo(TipoDocumento.valueOf(dto.getTipoDocumento().toUpperCase()));
        personaJuridica.getDocumento().setDetalle(dto.getDetalleDocumento());
        personaJuridica.getDireccion().setCalle(dto.getDireccion());

        return entidad;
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
}
