package com.donaciones.serviciodonacionesydonantes.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.dto.EntidadDto;
import com.donaciones.serviciodonacionesydonantes.models.entidadModel.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Contacto;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoContacto;

@Service
public class EntidadService {

    private final List<EntidadBeneficiaria> entidades = new ArrayList<>();

    public List<EntidadBeneficiaria> getEntidades() {
        return this.entidades;
    }

    public List<EntidadDto> listar() {
        List<EntidadDto> dtos = new ArrayList<>();
        for (int i = 0; i < entidades.size(); i++) {
            dtos.add(toDto(entidades.get(i), i + 1));
        }
        return dtos;
    }

    public EntidadDto obtener() {
        List<EntidadDto> conNecesidades = obtenerConNecesidadesInsatisfechas();
        return conNecesidades.isEmpty() ? null : conNecesidades.get(0);
    }

    public EntidadBeneficiaria obtener(String documentoEntidad) {
        return this.entidades.stream()
                .filter(entidad -> entidad.getPersonaJuridica() != null 
                        && entidad.getPersonaJuridica().getDocumento() != null 
                        && entidad.getPersonaJuridica().getDocumento().equals(documentoEntidad))
                .findFirst()
                .orElse(null);
    }

    public EntidadDto crear(EntidadDto dto) {
        List<Contacto> contactos = new ArrayList<>();
        if (dto.getEmail() != null && !dto.getEmail().isEmpty()) {
            contactos.add(new Contacto(TipoContacto.MAIL, dto.getEmail()));
        }
        if (dto.getTelefono() != null && !dto.getTelefono().isEmpty()) {
            contactos.add(new Contacto(TipoContacto.TELEFONO_FIJO, dto.getTelefono()));
        }
        
        PersonaJuridica pj = new PersonaJuridica(
            contactos,
            contactos.isEmpty() ? null : contactos.get(0),
            null,
            dto.getCuit(),
            dto.getRazonSocial(),
            new ArrayList<>(),
            null,
            dto.getRubro()
        );
        
        EntidadBeneficiaria nueva = new EntidadBeneficiaria(pj, new ArrayList<>());
        entidades.add(nueva);
        
        int id = entidades.size();
        dto.setId(id);
        return dto;
    }

    public EntidadDto modificar(int id, EntidadDto dto) {
        int index = id - 1;
        if (index < 0 || index >= entidades.size()) return null;
        
        EntidadBeneficiaria existente = entidades.get(index);
        PersonaJuridica pj = existente.getPersonaJuridica();
        pj.setRazonSocial(dto.getRazonSocial());
        pj.setDocumento(dto.getCuit());
        pj.setRubro(dto.getRubro());
        
        List<Contacto> contactos = new ArrayList<>();
        if (dto.getEmail() != null && !dto.getEmail().isEmpty()) {
            contactos.add(new Contacto(TipoContacto.MAIL, dto.getEmail()));
        }
        if (dto.getTelefono() != null && !dto.getTelefono().isEmpty()) {
            contactos.add(new Contacto(TipoContacto.TELEFONO_FIJO, dto.getTelefono()));
        }
        pj.setContactos(contactos);
        if (!contactos.isEmpty()) {
            pj.setContactoPredeterminado(contactos.get(0));
        }
        
        dto.setId(id);
        return dto;
    }

    public boolean eliminar(int id) {
        int index = id - 1;
        if (index < 0 || index >= entidades.size()) return false;
        entidades.remove(index);
        return true;
    }

    public List<EntidadDto> obtenerConNecesidadesInsatisfechas() {
        List<EntidadDto> resultado = new ArrayList<>();
        for (int i = 0; i < entidades.size(); i++) {
            EntidadBeneficiaria entidad = entidades.get(i);
            if (tieneNecesidadesInsatisfechas(entidad)) {
                resultado.add(toDto(entidad, i + 1));
            }
        }
        return resultado;
    } 

    private boolean tieneNecesidadesInsatisfechas(EntidadBeneficiaria entidad) {
        return !entidad.obtenerNecesidadesInsatisfechas().isEmpty();
    }

    public EntidadDto obtenerPorId(int id) {
        int index = id - 1;
        if (index < 0 || index >= entidades.size()) return null;
        return toDto(entidades.get(index), id);
    }

    private EntidadDto toDto(EntidadBeneficiaria entidad, int id) {
        if (entidad == null) return null;
        PersonaJuridica pj = entidad.getPersonaJuridica();
        String email = "";
        String telefono = "";
        if (pj.getContactos() != null) {
            email = pj.getContactos().stream()
                    .filter(c -> c.getTipo() == TipoContacto.MAIL)
                    .map(Contacto::getDetalle)
                    .findFirst().orElse("");
            telefono = pj.getContactos().stream()
                    .filter(c -> c.getTipo() == TipoContacto.TELEFONO_FIJO)
                    .map(Contacto::getDetalle)
                    .findFirst().orElse("");
        }
        return new EntidadDto(
            id,
            pj.getRazonSocial(),
            pj.getDocumento(),
            pj.getRubro(),
            email,
            telefono,
            ""
        );
    }
}