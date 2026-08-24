package com.donaciones.serviciodonacionesydonantes.entidad.dto;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoJuridico;

public record EntidadBeneficiariaDto(
    // datos de PersonaJuridica
    String razonSocial,
    TipoJuridico tipoJuridico,
    String rubro,
    
    // datos de Persona
    List<ContactoDto> contactos,
    DireccionDto direccion,
    DocumentoDto documento
) {}
