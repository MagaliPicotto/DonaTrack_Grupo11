package com.donaciones.serviciodonacionesydonantes.entidad.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;

/**
 * Entidad beneficiaria para la API. Las necesidades se consultan en /entidades/{id}/necesidades.
 * necesidadesVigentes: activas y sin cubrir. donacionesRecibidas: asignadas a la entidad y ya entregadas.
 * fechaBaja: null si está activa.
 */
public record EntidadResponse(
    UUID id,
    String razonSocial,
    String tipoJuridico,
    String rubro,
    DocumentoDto documento,
    DireccionDto direccion,
    List<ContactoDto> contactos,
    long necesidadesVigentes,
    long donacionesRecibidas,
    LocalDate fechaBaja
) {

    public static EntidadResponse de(EntidadBeneficiaria entidad, long necesidadesVigentes, long donacionesRecibidas) {
        PersonaJuridica persona = entidad.getPersonaJuridica();
        return new EntidadResponse(
            entidad.getId(),
            persona.getRazonSocial(),
            persona.getTipo() == null ? null : persona.getTipo().name(),
            persona.getRubro(),
            DocumentoDto.de(persona.getDocumento()),
            DireccionDto.de(persona.getDireccion()),
            ContactoDto.de(persona),
            necesidadesVigentes,
            donacionesRecibidas,
            entidad.getFechaBaja()
        );
    }
}
